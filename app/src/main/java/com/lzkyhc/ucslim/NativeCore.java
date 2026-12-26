package com.lzkyhc.ucslim;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

/**
 * Rust 原生核心（libucslim.so）的 JNI 桥接层。
 * 广告规则、官方图标发现、配置合并与精选内容数据由 Rust 实现；
 * 若 native 库加载失败或调用异常，所有公开方法均提供安全的 Java 兜底，绝不向宿主抛 UnsatisfiedLinkError。
 */
public final class NativeCore {
    private static final String TAG = "UCSlim";
    private static boolean loaded;

    private static final String[] FALLBACK_AD_HOSTS = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "alimama.com", "mmstat.com", "tanx.com", "gdt.qq.com", "pangolin-sdk-toutiao.com",
            "pangle.io", "ad.uc.cn", "ads.uc.cn", "adx.uc.cn", "adservice.uc.cn"
    };

    static {
        try {
            System.loadLibrary("ucslim");
            loaded = true;
        } catch (Throwable t) {
            Log.w(TAG, "native core load failed, fallback to Java", t);
            loaded = false;
        }
    }

    private NativeCore() {
    }

    private static native String nativeVersion();

    private static native boolean nativeIsAdHost(String host);

    private static native boolean nativeIsAdUrl(String url);

    private static native String defaultQuickLinks();

    private static native String mergeSettings(String base, String overlay);

    private static native String[] iconCandidates(String host, String name);

    private static native String[] parseIconLinks(String html, String baseUrl);

    private static native String[] feedCategories();

    private static native String feedItems(int offset, String category);

    public static boolean isLoaded() {
        return loaded;
    }

    public static String version() {
        if (loaded) {
            try {
                return nativeVersion();
            } catch (Throwable ignored) {
            }
        }
        return BuildConfig.VERSION_NAME;
    }

    public static boolean isAdHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase();
        if (loaded) {
            try {
                return nativeIsAdHost(h);
            } catch (Throwable ignored) {
            }
        }
        for (String d : FALLBACK_AD_HOSTS) {
            if (h.equals(d) || h.endsWith("." + d)) return true;
        }
        return false;
    }

    public static boolean isAdUrl(String url) {
        if (url == null) return false;
        if (loaded) {
            try {
                return nativeIsAdUrl(url);
            } catch (Throwable ignored) {
            }
        }
        String lower = url.toLowerCase();
        for (String h : FALLBACK_AD_HOSTS) {
            if (lower.contains("://" + h) || lower.contains("." + h + "/") || lower.contains("." + h + "?")) {
                return true;
            }
        }
        return lower.startsWith("bytedance://ad/");
    }

    public static String quickLinksJson() {
        if (loaded) {
            try {
                return defaultQuickLinks();
            } catch (Throwable ignored) {
            }
        }
        return DEFAULT_LINKS_FALLBACK;
    }

    public static String[] candidates(String host, String name) {
        if (loaded) {
            try {
                return iconCandidates(host, name);
            } catch (Throwable ignored) {
            }
        }
        String h = host == null ? "" : host.toLowerCase();
        return new String[]{
                "https://favicon.im/" + h + "?larger=true",
                "https://icon.horse/icon/" + h,
                "https://" + h + "/apple-touch-icon.png",
                "https://" + h + "/favicon.ico"
        };
    }

    public static String[] parseIcons(String html, String baseUrl) {
        if (loaded) {
            try {
                return parseIconLinks(html, baseUrl);
            } catch (Throwable ignored) {
            }
        }
        return new String[0];
    }

    public static String merge(String base, String overlay) {
        if (loaded) {
            try {
                return mergeSettings(base, overlay);
            } catch (Throwable ignored) {
            }
        }
        // Java 兜底：把 overlay 的键合并到 base 上（而不是整体丢弃 base）
        try {
            JSONObject out = new JSONObject(base != null ? base : "{}");
            JSONObject ov = new JSONObject(overlay != null ? overlay : "{}");
            Iterator<String> it = ov.keys();
            while (it.hasNext()) {
                String k = it.next();
                out.put(k, ov.opt(k));
            }
            return out.toString();
        } catch (Throwable t) {
            return overlay != null ? overlay : "{}";
        }
    }

    public static String[] categories() {
        if (loaded) {
            try {
                return feedCategories();
            } catch (Throwable ignored) {
            }
        }
        return new String[]{"全部", "热榜", "科技", "财经", "体育", "影视", "出行", "生活"};
    }

    public static JSONArray items(int offset, String category) {
        try {
            String raw = loaded ? feedItems(offset, category) : EMPTY_FEED;
            return new JSONArray(raw);
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    private static final String EMPTY_FEED = "[]";

    private static final String DEFAULT_LINKS_FALLBACK = "["
            + "{\"name\":\"百度\",\"url\":\"https://m.baidu.com\",\"icon\":\"baidu\"},"
            + "{\"name\":\"哔哩哔哩\",\"url\":\"https://m.bilibili.com\",\"icon\":\"bilibili\"},"
            + "{\"name\":\"知乎\",\"url\":\"https://zhuanlan.zhihu.com/\",\"icon\":\"zhihu\"},"
            + "{\"name\":\"微博\",\"url\":\"https://m.weibo.cn\",\"icon\":\"weibo\"},"
            + "{\"name\":\"淘宝\",\"url\":\"https://m.taobao.com\",\"icon\":\"taobao\"},"
            + "{\"name\":\"GitHub\",\"url\":\"https://github.com\",\"icon\":\"github\"},"
            + "{\"name\":\"豆瓣\",\"url\":\"https://m.douban.com\",\"icon\":\"douban\"},"
            + "{\"name\":\"京东\",\"url\":\"https://m.jd.com\",\"icon\":\"jd\"}"
            + "]";
}
