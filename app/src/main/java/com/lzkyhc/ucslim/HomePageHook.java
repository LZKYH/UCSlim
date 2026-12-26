package com.lzkyhc.ucslim;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import java.lang.ref.WeakReference;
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

/** 简洁主页注入：19.3.x 首页容器为 d52.t，旧版为 c52.u。 */
final class HomePageHook {
    private static final String TAG = "UCSlim";
    private static final int VIEW_TAG = 0x55435348;
    private static final Map<Object, HomePageView> sViews =
            Collections.synchronizedMap(new WeakHashMap<Object, HomePageView>());
    private static final Map<Object, Map<View, Integer>> sHidden =
            Collections.synchronizedMap(new WeakHashMap<Object, Map<View, Integer>>());
    private static final List<WeakReference<Object>> sTargets =
            Collections.synchronizedList(new ArrayList<WeakReference<Object>>());

    private HomePageHook() {
    }

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        // 19.3.8.x 主页容器（位于 WebWindow 内，仅承载首页，不影响网页浏览）
        hookContainer(lpparam.classLoader, "d52.t");
        // 19.0 之前的主页容器，保留兼容
        hookContainer(lpparam.classLoader, "c52.u");

        Config.addListener(new Runnable() {
            @Override
            public void run() {
                synchronized (sTargets) {
                    for (int i = sTargets.size() - 1; i >= 0; i--) {
                        final Object target = sTargets.get(i).get();
                        if (!(target instanceof View)) {
                            sTargets.remove(i);
                            continue;
                        }
                        ((View) target).post(new Runnable() {
                            @Override
                            public void run() {
                                apply(target);
                            }
                        });
                    }
                }
            }
        });
    }

    private static void hookContainer(ClassLoader cl, final String className) {
        try {
            Class<?> c = XposedHelpers.findClass(className, cl);
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    final Object target = param.thisObject;
                    synchronized (sTargets) { sTargets.add(new WeakReference<>(target)); }
                    apply(target);
                    ((View) target).post(new Runnable() {
                        @Override
                        public void run() {
                            apply(target);
                        }
                    });
                }
            });
            Log.i(TAG, "home container hooked: " + className);
        } catch (Throwable t) {
            Log.d(TAG, "home container not found: " + className);
        }
    }

    private static void apply(Object target) {
        try {
            ViewGroup base = (ViewGroup) target;
            HomePageView view = sViews.get(target);
            if (view == null) {
                view = new HomePageView(base.getContext());
                view.setTag(VIEW_TAG);
                view.setClickable(true);
                view.setElevation(1000f);
                base.addView(view, makeParams(base));
                sViews.put(target, view);
            }
            boolean enabled = Config.getBool(Config.KEY_CLEAN_HOME);
            if (enabled) {
                Map<View, Integer> hidden = sHidden.get(target);
                if (hidden == null) {
                    hidden = new HashMap<>();
                    sHidden.put(target, hidden);
                }
                for (int i = 0; i < base.getChildCount(); i++) {
                    View child = base.getChildAt(i);
                    if (child == view) continue;
                    if (!hidden.containsKey(child)) hidden.put(child, child.getVisibility());
                    if (child.getVisibility() != View.GONE) child.setVisibility(View.GONE);
                }
                view.setVisibility(View.VISIBLE);
                view.setElevation(1000f);
                view.bringToFront();
            } else {
                view.setVisibility(View.GONE);
                Map<View, Integer> hidden = sHidden.remove(target);
                if (hidden != null) {
                    for (Map.Entry<View, Integer> e : hidden.entrySet()) {
                        try {
                            e.getKey().setVisibility(e.getValue());
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "HomePageHook apply failed", t);
        }
    }

    private static ViewGroup.LayoutParams makeParams(ViewGroup parent) {
        if (parent instanceof FrameLayout) {
            return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        if (parent instanceof RelativeLayout) {
            return new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }
}
