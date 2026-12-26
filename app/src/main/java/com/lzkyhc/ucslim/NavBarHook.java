package com.lzkyhc.ucslim;

import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class NavBarHook {
    private static final int DRAMA_ITEM_ID = 220120;

    private static final Map<View, List<Removed>> sRemoved =
            Collections.synchronizedMap(new WeakHashMap<View, List<Removed>>());
    private static final List<WeakReference<View>> sBars =
            Collections.synchronizedList(new ArrayList<WeakReference<View>>());

    private static final class Removed {
        ViewGroup parent;
        View view;
        int index;
        ViewGroup.LayoutParams lp;
    }

    private NavBarHook() {
    }

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            Class<?> c = XposedHelpers.findClass("com.uc.browser.webwindow.WebWindowNavigationBar", lpparam.classLoader);
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    final View bar = (View) param.thisObject;
                    synchronized (sBars) { sBars.add(new WeakReference<>(bar)); }
                    bar.post(new Runnable() {
                        @Override
                        public void run() {
                            apply(bar);
                        }
                    });
                }
            });
            Config.addListener(new Runnable() {
                @Override
                public void run() {
                    synchronized (sBars) {
                        for (int i = sBars.size() - 1; i >= 0; i--) {
                            View v = sBars.get(i).get();
                            if (v == null) {
                                sBars.remove(i);
                            } else {
                                apply(v);
                            }
                        }
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void apply(View bar) {
        boolean hide = Config.getBool(Config.KEY_HIDE_DRAMA_TAB);
        List<Removed> removed = sRemoved.get(bar);
        if (hide) {
            if (removed != null && !removed.isEmpty()) return;
            List<Removed> list = new ArrayList<>();
            findAndRemove(bar, list);
            if (!list.isEmpty()) {
                sRemoved.put(bar, list);
            }
        } else {
            if (removed == null) return;
            for (Removed r : removed) {
                try {
                    if (r.view.getParent() instanceof ViewGroup) {
                        ((ViewGroup) r.view.getParent()).removeView(r.view);
                    }
                    if (r.parent != null) {
                        int idx = Math.max(0, Math.min(r.index, r.parent.getChildCount()));
                        r.parent.addView(r.view, idx, r.lp);
                    }
                } catch (Throwable ignored) {
                }
            }
            sRemoved.remove(bar);
        }
    }

    private static void findAndRemove(View v, List<Removed> out) {
        if (v == null) return;
        if (isDramaItem(v)) {
            if (v.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) v.getParent();
                Removed r = new Removed();
                r.parent = parent;
                r.view = v;
                r.index = parent.indexOfChild(v);
                r.lp = v.getLayoutParams();
                out.add(r);
                parent.removeView(v);
            }
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                findAndRemove(g.getChildAt(i), out);
            }
        }
    }

    private static boolean isDramaItem(View v) {
        try {
            CharSequence desc = v.getContentDescription();
            if (desc != null && "短剧".contentEquals(desc)) return true;
            Method m = idMethod(v.getClass());
            if (m == null) return false;
            Object id = m.invoke(v);
            return id instanceof Integer && (Integer) id == DRAMA_ITEM_ID;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 缓存每个类的 id 取值方法，避免对导航栏每个子 View 反复抛 NoSuchMethodException。 */
    private static final Map<Class<?>, Object> ID_METHODS = new HashMap<>();
    private static final Object NONE = new Object();

    private static Method idMethod(Class<?> cls) {
        Object cached;
        synchronized (ID_METHODS) {
            cached = ID_METHODS.get(cls);
            if (cached == null) {
                try {
                    cached = cls.getMethod("o");
                } catch (Throwable t) {
                    cached = NONE;
                }
                ID_METHODS.put(cls, cached);
            }
        }
        return cached instanceof Method ? (Method) cached : null;
    }
}
