package com.lzkyhc.ucslim;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 跨进程配置中心：
 * 模块设置页写 ucslim_prefs，通过广播 / Provider / Activity 结果多渠道同步给 UC；
 * UC 进程缓存模块快照与浏览器内快捷开关覆盖值，任一通道可用即可保证配置生效。
 * 搜索记录由 UC 原生搜索界面管理，主题模式默认跟随 UC 原生浅色/深色模式。
 */
public final class Config {
    private static final String TAG = "UCSlim";
    public static final String AUTHORITY = "com.lzkyhc.ucslim.config";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    public static final String PREFS = "ucslim_prefs";
    public static final String ACTION_UPDATED = "com.lzkyhc.ucslim.CONFIG_UPDATED";
    public static final String EXTRA_EFFECTIVE = "effective";
    private static final String LOCAL_PREFS = "ucslim_local";
    private static final String LK_MODULE_JSON = "module_json";
    private static final String LK_OVERRIDES = "overrides";

    public static final String KEY_AD_BLOCK = "adBlock";
    public static final String KEY_CLEAN_HOME = "cleanHome";
    public static final String KEY_HIDE_DRAMA_TAB = "hideDramaTab";
    public static final String KEY_SIMPLE_MINE = "simpleMine";
    public static final String KEY_QUICK_LINKS = "quickLinks";
    public static final String KEY_FEED_CATEGORY = "feedCategory";
    public static final String KEY_SEARCH_ENGINE = "searchEngine";
    public static final String KEY_THEME_MODE = "themeMode";

    /** 当前模块支持的全部配置键（用于过滤旧版本残留键与非法外部写入）。 */
    private static final List<String> ALLOWED_KEYS = java.util.Arrays.asList(
            KEY_AD_BLOCK, KEY_CLEAN_HOME, KEY_HIDE_DRAMA_TAB, KEY_SIMPLE_MINE,
            KEY_QUICK_LINKS, KEY_FEED_CATEGORY, KEY_SEARCH_ENGINE, KEY_THEME_MODE);

    public static boolean isValidKey(String key) {
        return key != null && ALLOWED_KEYS.contains(key);
    }

    private static JSONObject filterAllowed(JSONObject src) {
        JSONObject out = new JSONObject();
        if (src == null) return out;
        Iterator<String> it = src.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (isValidKey(k)) {
                try {
                    out.put(k, src.opt(k));
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    public static final int MAX_QUICK_LINKS = 8;

    public static final String DEFAULT_QUICK_LINKS = NativeCore.quickLinksJson();

    private static final JSONObject sValues = new JSONObject();
    private static Context sAppContext;
    private static boolean sInited;
    private static volatile long sLastReloadAt;
    private static volatile String sLastSyncedEngine;
    private static final List<Runnable> sListeners = new CopyOnWriteArrayList<>();

    private Config() {
    }

    public static synchronized void init(Context context) {
        if (sInited) return;
        sInited = true;
        Context app = context.getApplicationContext();
        sAppContext = app != null ? app : context;
        reload();
        try {
            ContentResolver cr = sAppContext.getContentResolver();
            cr.registerContentObserver(URI, true, new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange) {
                    reload();
                    notifyListeners();
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "register observer failed", t);
        }
        try {
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent != null) {
                        String eff = intent.getStringExtra(EXTRA_EFFECTIVE);
                        if (eff != null) applyExternal(eff);
                    }
                }
            };
            IntentFilter filter = new IntentFilter(ACTION_UPDATED);
            if (Build.VERSION.SDK_INT >= 33) {
                sAppContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                sAppContext.registerReceiver(receiver, filter);
            }
        } catch (Throwable t) {
            Log.w(TAG, "register config receiver failed", t);
        }
    }

    /**
     * 节流重载：Activity.onResume 会高频触发，避免每次都跨进程读取 Provider 造成卡顿。
     * 设置页返回时由 applyExternal 立即下发，不依赖本方法。
     */
    public static void reloadThrottled(long minIntervalMs) {
        if (android.os.SystemClock.elapsedRealtime() - sLastReloadAt < minIntervalMs) return;
        reload();
    }

    public static synchronized void reload() {
        sLastReloadAt = android.os.SystemClock.elapsedRealtime();
        SharedPreferences local = localPrefs();
        JSONObject module = null;
        if (sAppContext != null) {
            try {
                ContentResolver cr = sAppContext.getContentResolver();
                Bundle b = cr.call(URI, "getAll", null, null);
                if (b != null) {
                    String json = b.getString("json");
                    if (json != null) module = new JSONObject(json);
                }
            } catch (Throwable ignored) {
                // MIUI 可能拦截 Provider 拉起，退回本地缓存并等待广播下发
            }
        }
        JSONObject overrides = filterAllowed(readJson(local, LK_OVERRIDES));
        module = filterAllowed(module != null ? module : readJson(local, LK_MODULE_JSON));
        if (module.length() > 0) {
            String cached = local.getString(LK_MODULE_JSON, null);
            if (cached != null && !cached.equals(module.toString())) {
                overrides = new JSONObject();
            }
            local.edit()
                    .putString(LK_MODULE_JSON, module.toString())
                    .putString(LK_OVERRIDES, overrides.toString())
                    .apply();
        }
        JSONObject effective = new JSONObject();
        try {
            effective = new JSONObject(NativeCore.merge(module.toString(), overrides.toString()));
        } catch (Throwable ignored) {
            copyInto(module, effective);
            copyInto(overrides, effective);
        }
        applyEffective(effective);
    }

    /** 接收来自模块设置页的完整生效配置（Activity 结果 / 广播 / Intent）。 */
    public static synchronized void applyExternal(String json) {
        if (json == null) return;
        try {
            JSONObject obj = filterAllowed(new JSONObject(json));
            if (obj.length() == 0) return;
            SharedPreferences local = localPrefs();
            local.edit()
                    .putString(LK_MODULE_JSON, obj.toString())
                    .putString(LK_OVERRIDES, "{}")
                    .apply();
            applyEffective(obj);
            syncNativeEngineIfNeeded();
            notifyListeners();
        } catch (Throwable t) {
            Log.w(TAG, "applyExternal failed", t);
        }
    }

    private static void applyEffective(JSONObject effective) {
        synchronized (Config.class) {
            try {
                Iterator<String> it = sValues.keys();
                ArrayList<String> keys = new ArrayList<>();
                while (it.hasNext()) keys.add(it.next());
                for (String k : keys) sValues.remove(k);
                copyInto(effective, sValues);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 供 UC 主进程在 Activity 就绪后同步原生搜索引擎（避免 Application.attach 阶段过早调用）。 */
    public static void syncNativeEngineIfNeeded() {
        if (sAppContext == null) return;
        String engine = searchEngine();
        if (engine.isEmpty() || engine.equals(sLastSyncedEngine)) return;
        if (NativeSearchBridge.setCurrentEngine(sAppContext, engine)) {
            sLastSyncedEngine = engine;
        }
    }

    private static void copyInto(JSONObject src, JSONObject dst) {
        if (src == null) return;
        try {
            Iterator<String> it = src.keys();
            while (it.hasNext()) {
                String k = it.next();
                Object v = src.opt(k);
                if (v != null) dst.put(k, v);
            }
        } catch (Throwable ignored) {
        }
    }

    private static SharedPreferences localPrefs() {
        return sAppContext.getSharedPreferences(LOCAL_PREFS, Context.MODE_PRIVATE);
    }

    private static JSONObject readJson(SharedPreferences sp, String key) {
        try {
            String raw = sp.getString(key, null);
            if (raw != null && !raw.isEmpty()) return new JSONObject(raw);
        } catch (Throwable ignored) {
        }
        return new JSONObject();
    }

    /** 宿主 UC 的 Application Context，供 Theme 读取原生浅色/深色模式。 */
    public static Context hostContext() {
        return sAppContext;
    }

    /** 主题模式：0=跟随浏览器、1=浅色、2=深色。 */
    public static int themeMode() {
        try {
            String raw = getString(KEY_THEME_MODE, "0");
            int v = Integer.parseInt(raw.trim());
            if (v == Theme.MODE_LIGHT || v == Theme.MODE_DARK) return v;
        } catch (Throwable ignored) {
        }
        return Theme.MODE_FOLLOW;
    }

    public static boolean getBool(String key) {
        synchronized (Config.class) {
            if (sValues.has(key)) {
                Object v = sValues.opt(key);
                if (v instanceof Boolean) return (Boolean) v;
                if (v instanceof String) return "true".equalsIgnoreCase((String) v);
                if (v instanceof Number) return ((Number) v).intValue() != 0;
            }
        }
        return true;
    }

    public static String getString(String key, String def) {
        synchronized (Config.class) {
            if (sValues.has(key)) {
                Object v = sValues.opt(key);
                if (v != null) return String.valueOf(v);
            }
        }
        return def;
    }

    public static JSONArray getQuickLinks() {
        boolean explicit;
        synchronized (Config.class) {
            explicit = sValues.has(KEY_QUICK_LINKS);
        }
        String raw = getString(KEY_QUICK_LINKS, DEFAULT_QUICK_LINKS);
        try {
            JSONArray arr = clampLinks(new JSONArray(raw));
            // 显式配置过的空数组代表用户删光了快捷网址，不应自动恢复默认 8 个
            if (arr.length() > 0 || explicit) return arr;
        } catch (Throwable ignored) {
        }
        try {
            return clampLinks(new JSONArray(DEFAULT_QUICK_LINKS));
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    /** 统一裁剪到上限，避免旧版本残留的超长列表撑破主页网格与计数徽章。 */
    public static JSONArray clampLinks(JSONArray arr) {
        if (arr == null) return new JSONArray();
        if (arr.length() <= MAX_QUICK_LINKS) return arr;
        JSONArray out = new JSONArray();
        for (int i = 0; i < MAX_QUICK_LINKS; i++) out.put(arr.opt(i));
        return out;
    }

    public static String searchEngine() {
        String id = getString(KEY_SEARCH_ENGINE, SearchEngines.DEFAULT);
        if (id == null || id.trim().isEmpty()) return SearchEngines.DEFAULT;
        return SearchEngines.normalize(id.trim());
    }

    public static String exportEffective() {
        synchronized (Config.class) {
            return sValues.toString();
        }
    }

    /** 全部默认配置的完整 JSON（用于一键恢复默认并完整下发给 UC）。 */
    public static String defaultsJson() {
        JSONObject o = new JSONObject();
        try {
            o.put(KEY_AD_BLOCK, true);
            o.put(KEY_CLEAN_HOME, true);
            o.put(KEY_HIDE_DRAMA_TAB, true);
            o.put(KEY_SIMPLE_MINE, true);
            o.put(KEY_QUICK_LINKS, DEFAULT_QUICK_LINKS);
            o.put(KEY_FEED_CATEGORY, "全部");
            o.put(KEY_SEARCH_ENGINE, SearchEngines.DEFAULT);
            o.put(KEY_THEME_MODE, String.valueOf(Theme.MODE_FOLLOW));
        } catch (Throwable ignored) {
        }
        return o.toString();
    }

    public static void addListener(Runnable r) {
        if (r != null && !sListeners.contains(r)) sListeners.add(r);
    }

    public static void removeListener(Runnable r) {
        sListeners.remove(r);
    }

    public static void notifyListeners() {
        Handler h = new Handler(Looper.getMainLooper());
        for (Runnable r : sListeners) h.post(r);
    }

    /** 在 UC 进程内修改配置：写入本地覆盖值并立即生效。 */
    public static synchronized boolean set(Context context, String key, Object value) {
        if (!isValidKey(key) || context == null) return false;
        boolean ok = false;
        try {
            SharedPreferences local = localPrefs();
            JSONObject overrides = readJson(local, LK_OVERRIDES);
            if (value instanceof Boolean) overrides.put(key, (Boolean) value);
            else overrides.put(key, String.valueOf(value));
            local.edit().putString(LK_OVERRIDES, overrides.toString()).apply();
            synchronized (Config.class) {
                sValues.put(key, value);
            }
            ok = true;
        } catch (Throwable t) {
            Log.w(TAG, "save local config failed", t);
        }
        notifyListeners();
        return ok;
    }
}
