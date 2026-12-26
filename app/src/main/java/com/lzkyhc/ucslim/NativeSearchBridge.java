package com.lzkyhc.ucslim;

import android.content.Context;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * UC 原生搜索能力桥接：
 * - 调起原生搜索窗（ext:open_search → MessagePackerController 1035）
 * - 读取 CMS 下发的原生搜索引擎列表（vm2.c.E().F() → i21.c.getItems()）
 * - 读写 UC 原生当前搜索引擎（k8.g.k() 的 KEY_SEARCH_ENGINE_CUR）
 * 全部反射调用带完整兜底，任何 UC 版本签名变化都不影响模块存活。
 */
final class NativeSearchBridge {
    private static final String TAG = "UCSlim";
    private static final String KEY_SEARCH_ENGINE_CUR = "KEY_SEARCH_ENGINE_CUR";
    private static boolean sStoreBroken;

    static final class Engine {
        final String id;
        final String name;

        Engine(String id, String name) {
            this.id = id == null ? "" : id;
            this.name = name == null ? "" : name;
        }

        boolean valid() {
            return !id.isEmpty() && !name.isEmpty();
        }
    }

    private NativeSearchBridge() {
    }

    private static ClassLoader loader(Context context) {
        ClassLoader cl = Actions.hostClassLoader();
        return cl != null ? cl : (context == null ? null : context.getClassLoader());
    }

    /** 打开 UC 原生搜索界面；keyword 非空时预填到原生搜索框。 */
    static boolean openSearch(Context context, String keyword) {
        if (context == null) return false;
        String cmd = "ext:open_search";
        if (keyword != null && !keyword.trim().isEmpty()) {
            try {
                cmd += "?query=" + java.net.URLEncoder.encode(keyword.trim(), "UTF-8");
            } catch (java.io.UnsupportedEncodingException e) {
                cmd += "?query=" + keyword.trim();
            }
        }
        if (Actions.runExt(context, cmd)) return true;
        try {
            ClassLoader cl = loader(context);
            Class<?> c = Class.forName("com.uc.uidl.bridge.MessagePackerController", true, cl);
            Object inst = c.getMethod("getInstance").invoke(null);
            android.os.Bundle bundle = new android.os.Bundle();
            bundle.putString("key_ext_url", "ext:open_search");
            bundle.putString("query", keyword == null ? "" : keyword.trim());
            android.os.Message msg = android.os.Message.obtain();
            msg.what = 1035;
            msg.obj = bundle;
            Object r = c.getMethod("sendMessage", android.os.Message.class).invoke(inst, msg);
            return !Boolean.FALSE.equals(r);
        } catch (Throwable t) {
            Log.w(TAG, "open native search failed", t);
            return false;
        }
    }

    /** 读取 UC 当前 CMS 配置中的原生搜索引擎列表。 */
    static List<Engine> engines(Context context) {
        List<Engine> out = new ArrayList<>();
        try {
            ClassLoader cl = loader(context);
            Class<?> cms = Class.forName("vm2.c", true, cl);
            Object mgr = cms.getMethod("E").invoke(null);
            Object data = cms.getMethod("F").invoke(mgr);
            if (data == null) return out;
            Method getItems = data.getClass().getMethod("getItems");
            @SuppressWarnings("unchecked")
            List<?> items = (List<?>) getItems.invoke(data);
            if (items == null) return out;
            for (Object item : items) {
                if (item == null) continue;
                Engine e = new Engine(
                        invokeString(item, "w"),
                        invokeString(item, "z"));
                if (e.valid() && validEngineId(e.id) && !containsId(out, e.id)) out.add(e);
            }
            Log.i(TAG, "native engines loaded: " + out.size());
        } catch (Throwable t) {
            Log.d(TAG, "native engines unavailable: " + t.getClass().getSimpleName());
        }
        return out;
    }

    private static boolean containsId(List<Engine> list, String id) {
        for (Engine e : list) {
            if (e.id.equals(id)) return true;
        }
        return false;
    }

    /** 判断是否为合法搜索引擎 ID：仅接受纯 ASCII 的可搜索引擎标识，过滤「搜索大全」等聚合伪引擎。 */
    private static boolean validEngineId(String id) {
        if (id == null || id.isEmpty()) return false;
        for (int i = 0; i < id.length(); i++) {
            if (id.charAt(i) > 0x7F) return false;
        }
        return true;
    }

    private static String invokeString(Object target, String method) {
        try {
            Object v = target.getClass().getMethod(method).invoke(target);
            return v == null ? "" : String.valueOf(v);
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** 读取 UC 原生当前搜索引擎 ID。 */
    static String currentEngine(Context context) {
        try {
            Object store = settingsStore(context);
            if (store == null) return "";
            Object v = store.getClass().getMethod("o", String.class, String.class)
                    .invoke(store, KEY_SEARCH_ENGINE_CUR, "");
            return v == null ? "" : String.valueOf(v);
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** 设置 UC 原生搜索引擎 ID，并通知 UC 刷新搜索窗。 */
    static boolean setCurrentEngine(Context context, String id) {
        if (sStoreBroken || id == null || id.trim().isEmpty()) return false;
        try {
            Object store = settingsStore(context);
            if (store == null) return false;
            store.getClass().getMethod("F", String.class, String.class, boolean.class)
                    .invoke(store, KEY_SEARCH_ENGINE_CUR, id.trim(), true);
            Log.i(TAG, "native search engine set: " + id.trim());
            return true;
        } catch (Throwable t) {
            sStoreBroken = true;
            Log.d(TAG, "set native search engine failed: " + t.getClass().getSimpleName());
            return false;
        }
    }

    private static Object settingsStore(Context context) throws Exception {
        ClassLoader cl = loader(context);
        Class<?> k = Class.forName("k8.g", true, cl);
        return k.getMethod("k").invoke(null);
    }
}
