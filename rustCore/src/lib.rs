//! UCSlim 原生核心库（Rust）
//!
//! 职责：广告规则引擎、官方高清图标发现与 HTML 解析、跨进程配置合并、
//! 简洁主页精选内容数据。
//! Android 侧 Java 层仅保留 Xposed 入口与 View/网络胶水，核心逻辑全部下沉到此处。

use jni::objects::{JClass, JObject, JString};
use jni::sys::{jboolean, jint, jobjectArray, jstring};
use jni::JNIEnv;
use serde_json::{json, Map, Value};

const VERSION: &str = "2.4.0";

// ---------------------------------------------------------------------------
// 广告规则引擎
// ---------------------------------------------------------------------------

/// 广告域名后缀（小写），按后缀匹配 e.g. "ad.uc.cn" 命中 "x.ad.uc.cn"
const AD_DOMAINS: &[&str] = &[
    "doubleclick.net",
    "googlesyndication.com",
    "googleadservices.com",
    "alimama.com",
    "mmstat.com",
    "tanx.com",
    "gdt.qq.com",
    "e.qq.com",
    "pangolin-sdk-toutiao.com",
    "pangle.io",
    "snssdk.com",
    "umeng.com",
    "adsage.com",
    "adsmogo.com",
    "adview.cn",
    "admaster.com.cn",
    "miaozhen.com",
    "ad.uc.cn",
    "ads.uc.cn",
    "adx.uc.cn",
    "adservice.uc.cn",
    "ad.ucweb.com",
    "ad.ucmobile.com",
    "union.ucweb.com",
    "adx.ucweb.com",
    "noah.adn.huichuan",
    "meishu.sdk",
];

/// 广告跳转协议前缀
const AD_SCHEMES: &[&str] = &[
    "bytedance://",
    "snssdk",
    "kwai://",
    "ksnebula://",
    "pangle://",
    "gdtad://",
    "ucbrowser://ad",
    "adclick",
    "openapp.jdmobile://ad",
];

/// 判断是否为广告域名
pub fn is_ad_host(host: &str) -> bool {
    let h = host.trim().to_ascii_lowercase();
    if h.is_empty() {
        return false;
    }
    AD_DOMAINS
        .iter()
        .any(|d| h == *d || h.ends_with(&format!(".{}", d)))
}

/// 判断是否为广告 URL（含自定义协议）
pub fn is_ad_url(url: &str) -> bool {
    let u = url.trim().to_ascii_lowercase();
    if u.is_empty() {
        return false;
    }
    if u.starts_with("http://") || u.starts_with("https://") {
        if let Some(rest) = u.split("://").nth(1) {
            let host = rest.split('/').next().unwrap_or("");
            let host = host.split(':').next().unwrap_or("");
            if is_ad_host(host) {
                return true;
            }
        }
    }
    AD_SCHEMES.iter().any(|s| u.starts_with(s))
}

// ---------------------------------------------------------------------------
// 官方高清图标发现（App Store 圆角矩形官方图标优先）
// ---------------------------------------------------------------------------

/// 已知站点表：(域名后缀, App Store 查询词, App Store trackId)
const KNOWN_SITES: &[(&str, &str, Option<u64>)] = &[
    ("baidu.com", "百度", Some(382201844)),
    ("bilibili.com", "哔哩哔哩", Some(736740129)),
    ("b23.tv", "哔哩哔哩", Some(736740129)),
    ("zhihu.com", "知乎", Some(322702282)),
    ("weibo.com", "微博", Some(399208825)),
    ("weibo.cn", "微博", Some(399208825)),
    ("taobao.com", "淘宝", Some(387706088)),
    ("tb.cn", "淘宝", Some(387706088)),
    ("github.com", "GitHub", Some(1477376905)),
    ("douban.com", "豆瓣", Some(379164980)),
    ("jd.com", "京东", Some(389126496)),
    ("meishichina.com", "美食天下", Some(424182875)),
    ("smzdm.com", "什么值得买", Some(518213356)),
];

pub fn normalize_host(url: &str) -> String {
    let u = url.trim();
    let with_scheme = if u.starts_with("http://") || u.starts_with("https://") {
        u.to_string()
    } else {
        format!("https://{}", u)
    };
    // 无外部库，提取 authority 中的主机
    let host = with_scheme
        .split("://")
        .nth(1)
        .unwrap_or("")
        .split('/')
        .next()
        .unwrap_or("")
        .split('?')
        .next()
        .unwrap_or("")
        .split('#')
        .next()
        .unwrap_or("")
        .split(':')
        .next()
        .unwrap_or("")
        .to_ascii_lowercase();
    host.strip_prefix("www.")
        .or_else(|| host.strip_prefix("m."))
        .unwrap_or(&host)
        .to_string()
}

fn known_site(host: &str) -> Option<(&'static str, Option<u64>)> {
    if host.is_empty() {
        return None;
    }
    for (domain, term, id) in KNOWN_SITES {
        if host == *domain || host.ends_with(&format!(".{}", domain)) {
            return Some((term, *id));
        }
    }
    None
}

fn url_encode(s: &str) -> String {
    let mut out = String::with_capacity(s.len() * 3);
    for b in s.as_bytes() {
        match *b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(*b as char)
            }
            _ => out.push_str(&format!("%{:02X}", b)),
        }
    }
    out
}

/// 生成 iTunes Search API 查询地址，用于获取 512×512 App Store 官方圆角图标
pub fn app_store_search_url(name: &str) -> String {
    let q = url_encode(name.trim());
    format!(
        "https://itunes.apple.com/search?term={}&country=cn&entity=software&limit=3",
        q
    )
}

/// 生成 iTunes lookup 地址（已知 trackId 时最精确）
pub fn app_store_lookup_url(id: u64) -> String {
    format!("https://itunes.apple.com/lookup?id={}&country=cn", id)
}

/// 为任意站点生成官方高清图标候选 URL（按优先级从高到低）
pub fn icon_candidates(host: &str, name: &str) -> Vec<String> {
    let host = normalize_host(host);
    let mut out = Vec::new();
    if host.is_empty() {
        return out;
    }
    if let Some((term, track_id)) = known_site(&host) {
        if let Some(id) = track_id {
            out.push(app_store_lookup_url(id));
        }
        out.push(app_store_search_url(term));
    }
    if !name.trim().is_empty() {
        out.push(app_store_search_url(name));
    }
    out.push(format!("https://favicon.im/{}?larger=true", host));
    out.push(format!("https://icon.horse/icon/{}", host));
    out.push(format!("https://{}/apple-touch-icon.png", host));
    out.push(format!("https://{}/apple-touch-icon-precomposed.png", host));
    out.push(format!("https://{}/favicon.ico", host));
    out
}

/// 从 HTML 中解析官方图标链接（apple-touch-icon / icon / manifest），按尺寸降序
pub fn parse_icon_links(html: &str, base_url: &str) -> Vec<String> {
    let lower = html.to_ascii_lowercase();
    let mut found: Vec<(u32, String)> = Vec::new();
    let mut cursor = 0usize;

    while let Some(rel) = lower[cursor..].find("<link") {
        let start = cursor + rel;
        let end = lower[start..]
            .find('>')
            .map(|p| start + p + 1)
            .unwrap_or(lower.len());
        let tag = &html[start..end];
        cursor = end;

        // 仅关注图标类 link
        let rel_val = extract_attr(tag, "rel").unwrap_or_default().to_ascii_lowercase();
        if !(rel_val.contains("apple-touch-icon")
            || rel_val.contains("shortcut icon")
            || rel_val == "icon"
            || rel_val.contains("icon "))
        {
            continue;
        }
        let Some(href) = extract_attr(tag, "href") else {
            continue;
        };
        let href = href.trim();
        if href.is_empty() || href.starts_with("data:") {
            continue;
        }
        let sizes = extract_attr(tag, "sizes").unwrap_or_default().to_ascii_lowercase();
        let score = sizes
            .split_whitespace()
            .filter_map(|s| s.split('x').next().and_then(|n| n.parse::<u32>().ok()))
            .max()
            .unwrap_or(if rel_val.contains("apple-touch-icon") {
                180
            } else {
                32
            });
        let abs = resolve_url(base_url, href);
        found.push((score, abs));
    }

    // 按尺寸降序，保留顺序稳定并去重
    found.sort_by(|a, b| b.0.cmp(&a.0));
    let mut seen = std::collections::HashSet::new();
    found
        .into_iter()
        .map(|(_, u)| u)
        .filter(|u| seen.insert(u.clone()))
        .collect()
}

/// 提取标签属性值。要求属性名前是空白，避免把 data-href 误判成 href。
fn extract_attr(tag: &str, name: &str) -> Option<String> {
    let tag_l = tag.to_ascii_lowercase();
    let needle = format!("{}=", name);
    let mut search_from = 0usize;
    while let Some(rel) = tag_l[search_from..].find(&needle) {
        let i = search_from + rel;
        search_from = i + needle.len();
        // 属性名必须处于词边界（前面是空白或标签起始）
        if i > 0 {
            let prev = tag_l.as_bytes()[i - 1];
            if !prev.is_ascii_whitespace() {
                continue;
            }
        }
        let rest = &tag[i + needle.len()..];
        let quote = rest.chars().next()?;
        if quote != '"' && quote != '\'' {
            // 无引号属性（如 href=//example.com/a.png）
            let end = rest
                .find(|c: char| c.is_whitespace() || c == '>')
                .unwrap_or(rest.len());
            return Some(rest[..end].to_string());
        }
        let after = &rest[1..];
        let end = after.find(quote)?;
        return Some(after[..end].to_string());
    }
    None
}

/// 把图标 href 解析为绝对地址。相对路径以「页面所在目录」为基准，而非页面完整路径。
fn resolve_url(base: &str, href: &str) -> String {
    if href.starts_with("http://") || href.starts_with("https://") {
        return href.to_string();
    }
    if href.starts_with("//") {
        return format!("https:{}", href);
    }
    let (scheme, authority, path) = split_base(base);
    if href.starts_with('/') {
        return format!("{}{}{}", scheme, authority, href);
    }
    // 页面 URL 的最后一段视为文件名，相对路径基于其所在目录
    let dir = match path.rfind('/') {
        Some(pos) => &path[..pos],
        None => "",
    };
    let dir = if dir.is_empty() { "/".to_string() } else { format!("{}/", dir) };
    format!("{}{}{}{}", scheme, authority, dir, href)
}

/// 拆出 scheme://、authority 与 path（path 以 / 开头，可能为空）。
fn split_base(base: &str) -> (&str, &str, &str) {
    match base.find("://") {
        Some(pos) => {
            let scheme = &base[..pos + 3];
            let rest = &base[pos + 3..];
            match rest.find('/') {
                Some(slash) => (&scheme[..], &rest[..slash], &rest[slash..]),
                None => (scheme, rest, ""),
            }
        }
        None => ("https://", base, ""),
    }
}

// ---------------------------------------------------------------------------
// 默认快捷网址与配置合并
// ---------------------------------------------------------------------------

/// 默认快捷网址：内置 8 个 App Store 官方 512 圆角矩形图标
pub fn default_quick_links() -> String {
    let links = json!([
        {"name":"百度","url":"https://m.baidu.com","color":"#2D6CFF","icon":"baidu"},
        {"name":"哔哩哔哩","url":"https://m.bilibili.com","color":"#FB7299","icon":"bilibili"},
        {"name":"知乎","url":"https://zhuanlan.zhihu.com/","color":"#0066FF","icon":"zhihu"},
        {"name":"微博","url":"https://m.weibo.cn","color":"#FF8200","icon":"weibo"},
        {"name":"淘宝","url":"https://m.taobao.com","color":"#FF5000","icon":"taobao"},
        {"name":"GitHub","url":"https://github.com","color":"#24292F","icon":"github"},
        {"name":"豆瓣","url":"https://m.douban.com","color":"#00A862","icon":"douban"},
        {"name":"京东","url":"https://m.jd.com","color":"#E1251B","icon":"jd"}
    ]);
    links.to_string()
}

/// 合并两份配置 JSON（overlay 覆盖 base），保证配置同步不丢字段
pub fn merge_settings(base: &str, overlay: &str) -> String {
    let mut merged: Map<String, Value> = serde_json::from_str::<Value>(base)
        .ok()
        .and_then(|v| v.as_object().cloned())
        .unwrap_or_default();
    if let Ok(Value::Object(ov)) = serde_json::from_str::<Value>(overlay) {
        for (k, v) in ov {
            merged.insert(k, v);
        }
    }
    Value::Object(merged).to_string()
}

// ---------------------------------------------------------------------------
// 简洁主页「精选发现」内容（真实网站入口，非编造资讯）
// ---------------------------------------------------------------------------

struct FeedEntry {
    name: &'static str,
    subtitle: &'static str,
    url: &'static str,
    icon_key: &'static str,
}

struct FeedCategory {
    key: &'static str,
    label: &'static str,
    color: &'static str,
    bg: &'static str,
    entries: &'static [FeedEntry],
}

static FEED_CATEGORIES: &[FeedCategory] = &[
    FeedCategory {
        key: "hot",
        label: "热榜",
        color: "#FF5A3C",
        bg: "#FFF0EC",
        entries: &[
            FeedEntry { name: "百度热搜", subtitle: "实时热点榜单", url: "https://top.baidu.com/board", icon_key: "baidu" },
            FeedEntry { name: "知乎专栏", subtitle: "精选专栏文章", url: "https://zhuanlan.zhihu.com/", icon_key: "zhihu" },
            FeedEntry { name: "微博热搜", subtitle: "全网热议话题", url: "https://m.weibo.cn/p/index?containerid=106003type%3D25%26t%3D3%26disable_hot%3D1%26filter_type%3Drealtimehot", icon_key: "weibo" },
            FeedEntry { name: "B站排行", subtitle: "热门视频排行榜", url: "https://m.bilibili.com/ranking", icon_key: "bilibili" },
            FeedEntry { name: "今日热榜", subtitle: "全网热点聚合", url: "https://tophub.today/", icon_key: "tophub" },
        ],
    },
    FeedCategory {
        key: "tech",
        label: "科技",
        color: "#5B6BFF",
        bg: "#EEF0FF",
        entries: &[
            FeedEntry { name: "少数派", subtitle: "高效工作与数字生活", url: "https://sspai.com/", icon_key: "sspai" },
            FeedEntry { name: "IT之家", subtitle: "前沿科技资讯", url: "https://m.ithome.com/", icon_key: "ithome" },
            FeedEntry { name: "36氪", subtitle: "创投与商业观察", url: "https://m.36kr.com/", icon_key: "36kr" },
            FeedEntry { name: "爱范儿", subtitle: "产品设计新知", url: "https://www.ifanr.com/", icon_key: "ifanr" },
        ],
    },
    FeedCategory {
        key: "finance",
        label: "财经",
        color: "#00A862",
        bg: "#E8F8F1",
        entries: &[
            FeedEntry { name: "东方财富", subtitle: "行情与财经要闻", url: "https://wap.eastmoney.com/", icon_key: "eastmoney" },
            FeedEntry { name: "雪球", subtitle: "投资者社区", url: "https://xueqiu.com/", icon_key: "xueqiu" },
            FeedEntry { name: "第一财经", subtitle: "深度财经报道", url: "https://m.yicai.com/", icon_key: "yicai" },
            FeedEntry { name: "财联社", subtitle: "7×24 电报快讯", url: "https://m.cls.cn/", icon_key: "cls" },
        ],
    },
    FeedCategory {
        key: "sports",
        label: "体育",
        color: "#FF8A00",
        bg: "#FFF4E6",
        entries: &[
            FeedEntry { name: "虎扑", subtitle: "赛事讨论与社区", url: "https://m.hupu.com/", icon_key: "hupu" },
            FeedEntry { name: "懂球帝", subtitle: "足球资讯与数据", url: "https://m.dongqiudi.com/", icon_key: "dongqiudi" },
            FeedEntry { name: "新浪体育", subtitle: "综合赛事报道", url: "https://sports.sina.cn/", icon_key: "sinasports" },
            FeedEntry { name: "腾讯体育", subtitle: "综合赛事与资讯", url: "https://sports.qq.com/", icon_key: "tencentsports" },
        ],
    },
    FeedCategory {
        key: "film",
        label: "影视",
        color: "#FB7299",
        bg: "#FFF0F5",
        entries: &[
            FeedEntry { name: "豆瓣电影", subtitle: "口碑榜单与影评", url: "https://m.douban.com/movie/", icon_key: "douban" },
            FeedEntry { name: "猫眼电影", subtitle: "票房与正在热映", url: "https://m.maoyan.com/", icon_key: "maoyan" },
            FeedEntry { name: "B站首页", subtitle: "番剧与推荐", url: "https://m.bilibili.com/", icon_key: "bilibili" },
            FeedEntry { name: "豆瓣读书", subtitle: "书单与读书笔记", url: "https://m.douban.com/book/", icon_key: "douban" },
        ],
    },
    FeedCategory {
        key: "travel",
        label: "出行",
        color: "#2D9CDB",
        bg: "#EAF6FD",
        entries: &[
            FeedEntry { name: "马蜂窝", subtitle: "目的地攻略", url: "https://m.mafengwo.cn/", icon_key: "mafengwo" },
            FeedEntry { name: "携程旅行", subtitle: "机票酒店预订", url: "https://m.ctrip.com/", icon_key: "ctrip" },
            FeedEntry { name: "去哪儿", subtitle: "比价与行程", url: "https://m.qunar.com/", icon_key: "qunar" },
            FeedEntry { name: "高德地图", subtitle: "路线与本地生活", url: "https://m.amap.com/", icon_key: "amap" },
        ],
    },
    FeedCategory {
        key: "life",
        label: "生活",
        color: "#7B61FF",
        bg: "#F1EEFF",
        entries: &[
            FeedEntry { name: "小红书", subtitle: "生活方式灵感", url: "https://www.xiaohongshu.com/", icon_key: "xiaohongshu" },
            FeedEntry { name: "什么值得买", subtitle: "消费决策指南", url: "https://m.smzdm.com/", icon_key: "smzdm" },
            FeedEntry { name: "下厨房", subtitle: "家常菜谱", url: "https://m.xiachufang.com/", icon_key: "xiachufang" },
            FeedEntry { name: "美食天下", subtitle: "家常菜谱与美食灵感", url: "https://m.meishichina.com/", icon_key: "meishichina" },
        ],
    },
];

pub fn feed_categories() -> Vec<String> {
    let mut out = Vec::with_capacity(FEED_CATEGORIES.len() + 1);
    out.push("全部".to_string());
    for c in FEED_CATEGORIES {
        out.push(c.label.to_string());
    }
    out
}

/// 返回指定分类（或全部分类）的精选入口 JSON，offset 用于「换一换」轮转
pub fn feed_items(offset: i32, category: &str) -> String {
    let mut arr = Vec::new();
    for cat in FEED_CATEGORIES {
        if !category.is_empty() && category != "全部" && category != cat.label && category != cat.key {
            continue;
        }
        let n = cat.entries.len();
        let shift = ((offset.rem_euclid(n as i32)) as usize).min(n - 1);
        for i in 0..n {
            let e = &cat.entries[(i + shift) % n];
            arr.push(json!({
                "name": e.name,
                "subtitle": e.subtitle,
                "url": e.url,
                "tag": cat.label,
                "color": cat.color,
                "bg": cat.bg,
                "iconKey": e.icon_key
            }));
        }
    }
    Value::Array(arr).to_string()
}

// ---------------------------------------------------------------------------
// JNI 桥接
// ---------------------------------------------------------------------------

fn jstring_to_string(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s)
        .map(|v| v.into())
        .unwrap_or_default()
}

fn return_string(env: &mut JNIEnv, s: String) -> jstring {
    env.new_string(s)
        .map(|v| v.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn return_string_array(env: &mut JNIEnv, items: Vec<String>) -> jobjectArray {
    // JNI 中 panic 会直接 abort 宿主进程，任何失败都必须降级为返回空
    let Ok(class) = env.find_class("java/lang/String") else {
        return std::ptr::null_mut();
    };
    let len = items.len() as i32;
    let Ok(arr) = env.new_object_array(len, class, JObject::null()) else {
        return std::ptr::null_mut();
    };
    for (i, item) in items.iter().enumerate() {
        if let Ok(js) = env.new_string(item) {
            let _ = env.set_object_array_element(&arr, i as i32, js);
        }
    }
    arr.into_raw()
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_nativeVersion(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    return_string(&mut env, VERSION.to_string())
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_nativeIsAdHost(
    mut env: JNIEnv,
    _class: JClass,
    host: JString,
) -> jboolean {
    is_ad_host(&jstring_to_string(&mut env, host)) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_nativeIsAdUrl(
    mut env: JNIEnv,
    _class: JClass,
    url: JString,
) -> jboolean {
    is_ad_url(&jstring_to_string(&mut env, url)) as jboolean
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_defaultQuickLinks(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    return_string(&mut env, default_quick_links())
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_mergeSettings(
    mut env: JNIEnv,
    _class: JClass,
    base: JString,
    overlay: JString,
) -> jstring {
    let b = jstring_to_string(&mut env, base);
    let o = jstring_to_string(&mut env, overlay);
    return_string(&mut env, merge_settings(&b, &o))
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_iconCandidates(
    mut env: JNIEnv,
    _class: JClass,
    host: JString,
    name: JString,
) -> jobjectArray {
    let h = jstring_to_string(&mut env, host);
    let n = jstring_to_string(&mut env, name);
    return_string_array(&mut env, icon_candidates(&h, &n))
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_parseIconLinks(
    mut env: JNIEnv,
    _class: JClass,
    html: JString,
    base_url: JString,
) -> jobjectArray {
    let h = jstring_to_string(&mut env, html);
    let b = jstring_to_string(&mut env, base_url);
    return_string_array(&mut env, parse_icon_links(&h, &b))
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_feedCategories(
    mut env: JNIEnv,
    _class: JClass,
) -> jobjectArray {
    return_string_array(&mut env, feed_categories())
}

#[no_mangle]
pub extern "system" fn Java_com_lzkyhc_ucslim_NativeCore_feedItems(
    mut env: JNIEnv,
    _class: JClass,
    offset: jint,
    category: JString,
) -> jstring {
    let c = jstring_to_string(&mut env, category);
    return_string(&mut env, feed_items(offset, &c))
}

/// 供宿主环境（PC 测试）验证核心算法
#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ad_rules() {
        assert!(is_ad_host("ad.uc.cn"));
        assert!(is_ad_host("x.doubleclick.net"));
        assert!(!is_ad_host("m.baidu.com"));
        assert!(is_ad_url("https://ad.uc.cn/a.png"));
        assert!(is_ad_url("bytedance://ad/1"));
        assert!(!is_ad_url("https://m.bilibili.com/"));
    }

    #[test]
    fn icon_parsing() {
        let html = r#"<link rel="apple-touch-icon" sizes="180x180" href="/icon180.png">
            <link rel="icon" sizes="32x32" href="//cdn.example.com/fav.png">"#;
        let links = parse_icon_links(html, "https://example.com/home");
        assert_eq!(links[0], "https://example.com/icon180.png");
        assert_eq!(links[1], "https://cdn.example.com/fav.png");
    }

    #[test]
    fn feed_data() {
        let s = feed_items(1, "热榜");
        assert!(s.contains("百度热搜"));
        assert!(s.contains("知乎专栏"));
        assert_eq!(feed_categories().first().map(String::as_str), Some("全部"));
        // 全部分类应包含所有分类的入口，且不再输出未使用字段
        let all = feed_items(0, "");
        assert!(all.contains("什么值得买"));
        assert!(!all.contains("\"accent\""));
        assert!(!all.contains("\"icon\":"));
    }

    #[test]
    fn url_resolution() {
        // 相对路径基于页面所在目录，而不是页面完整路径
        assert_eq!(resolve_url("https://example.com/home", "a.png"), "https://example.com/a.png");
        assert_eq!(resolve_url("https://example.com/dir/home", "a.png"), "https://example.com/dir/a.png");
        assert_eq!(resolve_url("https://example.com", "/a.png"), "https://example.com/a.png");
        assert_eq!(resolve_url("https://example.com/dir/", "a.png"), "https://example.com/dir/a.png");
        assert_eq!(resolve_url("https://example.com/x", "//cdn.cn/a.png"), "https://cdn.cn/a.png");
        assert_eq!(resolve_url("https://example.com/x", "https://a.cn/b.png"), "https://a.cn/b.png");
    }

    #[test]
    fn attr_boundary() {
        // data-href 不应被当成 href
        let tag = r#"<link rel="icon" data-href="/bad.png" href="/good.png">"#;
        assert_eq!(extract_attr(tag, "href").as_deref(), Some("/good.png"));
        assert_eq!(extract_attr(tag, "rel").as_deref(), Some("icon"));
        let unquoted = r#"<link rel=icon href=//cdn.cn/a.png>"#;
        assert_eq!(extract_attr(unquoted, "href").as_deref(), Some("//cdn.cn/a.png"));
    }

    #[test]
    fn config_merge_keeps_base() {
        let merged = merge_settings(r#"{"adBlock":true,"cleanHome":false}"#, r#"{"cleanHome":true}"#);
        let v: Value = serde_json::from_str(&merged).unwrap();
        assert_eq!(v["adBlock"], Value::Bool(true));
        assert_eq!(v["cleanHome"], Value::Bool(true));
    }
}
