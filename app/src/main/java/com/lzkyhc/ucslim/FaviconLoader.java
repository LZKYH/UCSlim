package com.lzkyhc.ucslim;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 官方高清图标引擎：
 * 1) 默认站点内置 512×512 App Store 官方圆角矩形图标（离线秒开、高清无码）；
 * 2) 任意网址自动通过 Rust 生成候选（App Store 官方图标 / apple-touch-icon / favicon.im 等），
 *    解析站点 HTML 与 iTunes JSON，按分辨率择优选取，磁盘缓存。
 */
final class FaviconLoader {
    /** 显示尺寸最大约 52dp（3x 密度 ≈156px），256px 已足够清晰，可显著降低常驻内存。 */
    private static final int MAX_ICON_PX = 256;

    private static final Map<String, Bitmap> MEMORY =
            Collections.synchronizedMap(new HashMap<String, Bitmap>());
    private static final Map<String, String> KNOWN = new HashMap<>();
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        KNOWN.put("baidu.com", "baidu");
        KNOWN.put("bilibili.com", "bilibili");
        KNOWN.put("b23.tv", "bilibili");
        KNOWN.put("zhihu.com", "zhihu");
        KNOWN.put("weibo.com", "weibo");
        KNOWN.put("weibo.cn", "weibo");
        KNOWN.put("taobao.com", "taobao");
        KNOWN.put("tb.cn", "taobao");
        KNOWN.put("github.com", "github");
        KNOWN.put("douban.com", "douban");
        KNOWN.put("jd.com", "jd");
        KNOWN.put("meishichina.com", "meishichina");
        KNOWN.put("smzdm.com", "smzdm");
    }

    private FaviconLoader() {
    }

    static String hostOf(String url) {
        if (TextUtils.isEmpty(url)) return "";
        try {
            String u = url.trim();
            if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
            String host = Uri.parse(u).getHost();
            if (host == null) return "";
            host = host.toLowerCase();
            if (host.startsWith("www.")) host = host.substring(4);
            if (host.startsWith("m.")) host = host.substring(2);
            return host;
        } catch (Throwable t) {
            return "";
        }
    }

    static String knownKey(String host) {
        if (TextUtils.isEmpty(host)) return null;
        for (Map.Entry<String, String> e : KNOWN.entrySet()) {
            if (host.equals(e.getKey()) || host.endsWith("." + e.getKey())) return e.getValue();
        }
        return null;
    }

    /** 读取内置 App Store 官方图标（优先 ic_app_，兼容 ic_site_），统一降采样到显示所需尺寸。 */
    static synchronized Bitmap getKnownBitmap(Context context, String key) {
        if (key == null) return null;
        String cacheKey = "asset:" + key;
        Bitmap cached = MEMORY.get(cacheKey);
        if (cached != null) return cached;
        String[] names = {"ic_app_" + key + ".png", "ic_site_" + key + ".png"};
        for (String name : names) {
            Bitmap bmp = decodeAsset(context, "sites/" + name);
            if (bmp == null) bmp = decodeAsset(context, "assets/sites/" + name);
            if (bmp != null) {
                bmp = downscale(bmp, MAX_ICON_PX);
                MEMORY.put(cacheKey, bmp);
                return bmp;
            }
        }
        return null;
    }

    private static Bitmap decodeAsset(Context context, String path) {
        try (InputStream is = FaviconLoader.class.getClassLoader().getResourceAsStream("assets/" + path)) {
            if (is != null) {
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (bmp != null) return bmp;
            }
        } catch (Throwable ignored) {
        }
        try (InputStream is = context.getAssets().open(path)) {
            return BitmapFactory.decodeStream(is);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 用户上传的自定义图标按内容缓存，避免每次列表重建都重复 Base64 解码。 */
    static synchronized Bitmap customBitmap(String base64) {
        if (TextUtils.isEmpty(base64)) return null;
        String cacheKey = "custom:" + base64.hashCode() + ":" + base64.length();
        Bitmap cached = MEMORY.get(cacheKey);
        if (cached != null) return cached;
        try {
            byte[] bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bmp == null) return null;
            bmp = downscale(bmp, MAX_ICON_PX);
            MEMORY.put(cacheKey, bmp);
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap downscale(Bitmap src, int max) {
        if (src == null) return null;
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= max && h <= max) return src;
        float scale = Math.min((float) max / w, (float) max / h);
        int nw = Math.max(1, Math.round(w * scale));
        int nh = Math.max(1, Math.round(h * scale));
        Bitmap out = Bitmap.createScaledBitmap(src, nw, nh, true);
        if (out != src) src.recycle();
        return out;
    }

    static synchronized Bitmap getDiskBitmap(Context context, String host) {
        if (context == null || TextUtils.isEmpty(host)) return null;
        Bitmap mem = MEMORY.get(host);
        if (mem != null) return mem;
        try {
            File f = diskFile(context, host);
            if (f.exists()) {
                Bitmap bmp = downscale(BitmapFactory.decodeFile(f.getAbsolutePath()), MAX_ICON_PX);
                if (bmp != null) {
                    MEMORY.put(host, bmp);
                    return bmp;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    interface Callback {
        void onLoaded(Bitmap bitmap);
    }

    /** 正在解析中的域名对应的等待回调，避免同一域名被重复并发请求。 */
    private static final Map<String, List<Callback>> PENDING = new HashMap<>();

    static void fetch(final Context context, final String host, final String name, final Callback cb) {
        if (context == null || TextUtils.isEmpty(host) || cb == null) return;
        synchronized (PENDING) {
            List<Callback> list = PENDING.get(host);
            if (list != null) {
                list.add(cb);
                return;
            }
            list = new ArrayList<>();
            list.add(cb);
            PENDING.put(host, list);
        }
        POOL.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap resolved = null;
                try {
                    resolved = resolveOfficialIcon(context, host, name);
                } catch (Throwable ignored) {
                }
                final Bitmap bmp = resolved;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        List<Callback> callbacks;
                        synchronized (PENDING) {
                            callbacks = PENDING.remove(host);
                        }
                        if (bmp != null && callbacks != null) {
                            for (Callback c : callbacks) {
                                try {
                                    c.onLoaded(bmp);
                                } catch (Throwable ignored) {
                                }
                            }
                        }
                    }
                });
            }
        });
    }

    /** 按官方来源优先级解析最高清图标。 */
    private static Bitmap resolveOfficialIcon(Context context, String host, String name) {
        Bitmap cached = getDiskBitmap(context, host);
        if (cached != null) return cached;

        Bitmap best = null;
        int bestArea = 0;
        List<String> visited = new ArrayList<>();
        String[] candidates = NativeCore.candidates(host, name);
        // 最多处理 16 个候选（含 HTML 解析追加的官方图标）
        for (int i = 0; i < candidates.length && visited.size() < 16; i++) {
            String url = candidates[i];
            if (TextUtils.isEmpty(url) || visited.contains(url)) continue;
            visited.add(url);
            Response r = request(url, false);
            if (r == null) continue;

            if (r.contentType != null && r.contentType.contains("json")) {
                // iTunes 查询：提取 artworkUrl512（App Store 官方圆角图标）
                List<String> arts = extractItunesArt(r.text);
                for (String art : arts) {
                    if (visited.contains(art)) continue;
                    visited.add(art);
                    Response img = request(art, true);
                    if (img != null && img.bitmap != null) {
                        int area = img.bitmap.getWidth() * img.bitmap.getHeight();
                        if (area > bestArea) {
                            best = img.bitmap;
                            bestArea = area;
                        }
                        if (bestArea >= MAX_ICON_PX * MAX_ICON_PX) break;
                    }
                }
            } else if (r.bitmap != null) {
                int area = r.bitmap.getWidth() * r.bitmap.getHeight();
                if (area > bestArea) {
                    best = r.bitmap;
                    bestArea = area;
                }
                if (bestArea >= MAX_ICON_PX * MAX_ICON_PX) break;
            } else if (r.text != null && r.text.contains("<link")) {
                // 站点首页 HTML：解析 apple-touch-icon / 大尺寸 icon
                String[] links = NativeCore.parseIcons(r.text, url);
                for (String link : links) {
                    if (!visited.contains(link) && visited.size() < 16) {
                        visited.add(link);
                        candidates = append(candidates, link);
                    }
                }
            }
        }

        // 拒绝 16×16 等低清图（小于 32px 且已有更好选择时不用）
        if (best != null && bestArea >= 32 * 32) {
            synchronized (FaviconLoader.class) {
                MEMORY.put(host, best);
            }
            saveDisk(context, host, best);
            return best;
        }
        return null;
    }

    private static String[] append(String[] arr, String item) {
        String[] next = new String[arr.length + 1];
        System.arraycopy(arr, 0, next, 0, arr.length);
        next[arr.length] = item;
        return next;
    }

    private static List<String> extractItunesArt(String json) {
        List<String> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray results = root.optJSONArray("results");
            if (results == null) return out;
            for (int i = 0; i < results.length(); i++) {
                JSONObject o = results.optJSONObject(i);
                if (o == null) continue;
                String art = o.optString("artworkUrl512", "");
                if (TextUtils.isEmpty(art)) art = o.optString("artworkUrl100", "");
                if (!TextUtils.isEmpty(art)) {
                    out.add(art.replace("100x100bb", "512x512bb"));
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static final class Response {
        Bitmap bitmap;
        String text;
        String contentType;
    }

    private static Response request(String url, boolean imageOnly) {
        if (url == null || (!url.startsWith("https://") && !url.startsWith("http://"))) return null;
        HttpURLConnection conn = null;
        try {
            URL u = new URL(url);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148 Safari/604.1");
            conn.setRequestProperty("Accept", "image/png,image/jpeg,image/*,application/json,text/html,*/*;q=0.8");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            long len = conn.getContentLengthLong();
            if (len > 2 * 1024 * 1024) return null;
            String ct = conn.getContentType();
            Response res = new Response();
            res.contentType = ct == null ? "" : ct.toLowerCase();
            byte[] bytes = readAll(conn.getInputStream(), 2 * 1024 * 1024);
            if (bytes == null || bytes.length == 0) return null;
            if (!imageOnly && (res.contentType.contains("json") || res.contentType.contains("html")
                    || res.contentType.contains("text"))) {
                res.text = new String(bytes, StandardCharsets.UTF_8);
                return res;
            }
            if (res.contentType.contains("image") || imageOnly || isImageMagic(bytes)) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
                if (opts.outWidth >= 24 && opts.outHeight >= 24
                        && opts.outWidth <= 2048 && opts.outHeight <= 2048) {
                    res.bitmap = downscale(BitmapFactory.decodeByteArray(bytes, 0, bytes.length), MAX_ICON_PX);
                }
            }
            return res.bitmap != null || res.text != null ? res : null;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean isImageMagic(byte[] b) {
        boolean png = b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        boolean jpeg = b.length > 3 && b[0] == (byte) 0xFF && b[1] == (byte) 0xD8 && b[2] == (byte) 0xFF;
        boolean webp = b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[8] == 'W' && b[9] == 'E';
        return png || jpeg || webp;
    }

    private static byte[] readAll(InputStream is, int max) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) {
                if (bos.size() + n > max) return null;
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    private static File cacheDir(Context context) {
        File d = new File(context.getCacheDir(), "ucslim_icons_v2");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static File diskFile(Context context, String host) {
        return new File(cacheDir(context), md5(host) + ".png");
    }

    private static void saveDisk(Context context, String host, Bitmap bmp) {
        try (FileOutputStream fos = new FileOutputStream(diskFile(context, host))) {
            bmp.compress(Bitmap.CompressFormat.PNG, 95, fos);
        } catch (Throwable ignored) {
        }
    }

    private static String md5(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Throwable t) {
            return String.valueOf(s.hashCode());
        }
    }
}
