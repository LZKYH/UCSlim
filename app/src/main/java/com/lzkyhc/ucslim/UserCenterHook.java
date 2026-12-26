package com.lzkyhc.ucslim;

import android.util.Log;
import android.view.Gravity;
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

/**
 * 「我的」页注入：
 * - 极简模式：覆盖自绘 MinePageView，保留底部导航栏；
 * - 原版模式：恢复原版 Flutter 页面，仅在底部导航栏上方嵌入 UCSlim 设置入口条。
 * 关键：使用自建 FrameLayout 承载注入视图，内部用标准 FrameLayout.LayoutParams 精确定位，
 * 避免依赖宿主私有布局参数导致铺满全屏遮挡原版页面。
 */
final class UserCenterHook {
    private static final String TAG = "UCSlim";
    private static final int TAG_MINE = 0x5543534D;
    private static final int TAG_BAR = 0x55435342;

    private static final class Holder {
        FrameLayout overlay;
        MinePageView mine;
        SettingsEntryBar bar;
        final Map<View, Integer> hidden = new HashMap<>();
        boolean dark;
    }

    private static final Map<Object, Holder> sHolders =
            Collections.synchronizedMap(new WeakHashMap<Object, Holder>());
    private static final List<WeakReference<Object>> sWindows =
            Collections.synchronizedList(new ArrayList<WeakReference<Object>>());

    private UserCenterHook() {
    }

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        String[] classes = {
                "com.uc.browser.business.account.dex.view.flutterAccount.FlutterAccountUserCenterWindow",
                "com.uc.browser.business.account.dex.view.newAccount.NewAccountUserCenterWindow",
                "com.uc.browser.business.account.dex.view.newAccount.UserCenterWindow"
        };
        for (String cn : classes) {
            try {
                Class<?> c = XposedHelpers.findClass(cn, lpparam.classLoader);
                XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        final Object win = param.thisObject;
                        synchronized (sWindows) { sWindows.add(new WeakReference<>(win)); }
                        ((View) win).post(new Runnable() {
                            @Override
                            public void run() {
                                attach(win);
                            }
                        });
                    }
                });
            } catch (Throwable ignored) {
            }
        }
        Config.addListener(new Runnable() {
            @Override
            public void run() {
                synchronized (sWindows) {
                    for (int i = sWindows.size() - 1; i >= 0; i--) {
                        Object w = sWindows.get(i).get();
                        if (w == null) {
                            sWindows.remove(i);
                            continue;
                        }
                        ((View) w).post(new Runnable() {
                            @Override
                            public void run() {
                                apply(w);
                            }
                        });
                    }
                }
            }
        });
    }

    private static void attach(Object window) {
        try {
            ViewGroup base = (ViewGroup) XposedHelpers.callMethod(window, "getBaseLayer");
            if (base == null) return;
            Holder h = sHolders.get(window);
            if (h == null) {
                h = new Holder();
                int navBottom = Ui.dp(base.getContext(), 56);
                FrameLayout overlay = new FrameLayout(base.getContext());
                overlay.setTag(TAG_MINE);
                overlay.setClickable(false); // 让空白区域触摸穿透到原版 Flutter 页面
                base.addView(overlay, makeFullParams(base));

                h.overlay = overlay;
                h.mine = new MinePageView(base.getContext());
                h.mine.setTag(TAG_MINE);
                FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                mlp.bottomMargin = navBottom;
                overlay.addView(h.mine, mlp);

                h.bar = new SettingsEntryBar(base.getContext());
                h.dark = Theme.isDark(base.getContext());
                h.bar.setTag(TAG_BAR);
                FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.gravity = Gravity.BOTTOM;
                int margin = Ui.dp(base.getContext(), 12);
                blp.setMargins(margin, 0, margin, navBottom + Ui.dp(base.getContext(), 6));
                overlay.addView(h.bar, blp);

                sHolders.put(window, h);
            }
            apply(window);
        } catch (Throwable t) {
            Log.w(TAG, "UserCenterHook attach failed", t);
        }
    }

    private static void apply(Object window) {
        Holder h = sHolders.get(window);
        if (h == null) return;
        try {
            ViewGroup base = (ViewGroup) XposedHelpers.callMethod(window, "getBaseLayer");
            if (base == null) return;
            boolean dark = Theme.isDark(base.getContext());
            if (dark != h.dark) {
                base.removeView(h.overlay);
                sHolders.remove(window);
                attach(window);
                return;
            }
            boolean simple = Config.getBool(Config.KEY_SIMPLE_MINE);
            if (simple) {
                // 隐藏原版页面（保留底部导航栏）
                for (int i = 0; i < base.getChildCount(); i++) {
                    View child = base.getChildAt(i);
                    if (child == h.overlay) continue;
                    if (isBottomNav(child)) {
                        child.setVisibility(View.VISIBLE);
                        child.setElevation(1200f);
                        continue;
                    }
                    if (!h.hidden.containsKey(child)) {
                        h.hidden.put(child, child.getVisibility());
                    }
                    if (child.getVisibility() != View.GONE) child.setVisibility(View.GONE);
                }
                h.overlay.setVisibility(View.VISIBLE);
                h.mine.setVisibility(View.VISIBLE);
                h.bar.setVisibility(View.GONE);
                bringNavToFront(base);
            } else {
                // 恢复原版页面，仅保留设置入口条
                for (Map.Entry<View, Integer> e : h.hidden.entrySet()) {
                    try {
                        e.getKey().setVisibility(e.getValue());
                    } catch (Throwable ignored) {
                    }
                }
                h.hidden.clear();
                h.mine.setVisibility(View.GONE);
                h.bar.setVisibility(View.VISIBLE);
                h.overlay.setVisibility(View.VISIBLE);
                bringNavToFront(base);
            }
        } catch (Throwable t) {
            Log.w(TAG, "UserCenterHook apply failed", t);
        }
    }

    private static void bringNavToFront(ViewGroup base) {
        for (int i = 0; i < base.getChildCount(); i++) {
            View child = base.getChildAt(i);
            if (isBottomNav(child)) {
                child.setVisibility(View.VISIBLE);
                child.setElevation(1200f);
                child.bringToFront();
            }
        }
        View nav = base.findViewById(4097);
        if (nav != null) {
            nav.setVisibility(View.VISIBLE);
            nav.bringToFront();
        }
    }

    /** 铺满 base 的布局参数：优先标准 FrameLayout/RelativeLayout 参数（宿主 addView 会自动转换私有类型）。 */
    private static ViewGroup.LayoutParams makeFullParams(ViewGroup parent) {
        if (parent instanceof FrameLayout) {
            return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        if (parent instanceof RelativeLayout) {
            return new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** 判断是否「我的」页自带的底部导航栏，需保留显示。 */
    private static boolean isBottomNav(View v) {
        if (v == null) return false;
        String n = v.getClass().getName();
        return v.getId() == 4097 || n.endsWith("1.j") || n.contains("NavigationBar") || n.contains("TabBar");
    }
}
