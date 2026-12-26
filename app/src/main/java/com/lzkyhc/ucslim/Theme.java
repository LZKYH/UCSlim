package com.lzkyhc.ucslim;

import android.content.Context;
import android.content.res.Configuration;

/**
 * 动态主题中心：默认跟随 UC 浏览器原生浅色/深色模式。
 * UC 进程内通过宿主 Application Context 的 Configuration.uiMode 读取（与 UC 自身 h62.a.c() 同源），
 * 由 XposedEntry Hook 主题切换消息调用 Config.notifyListeners() 通知所有注入视图重建。
 */
public final class Theme {
    public static final int MODE_FOLLOW = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    private Theme() {
    }

    public static boolean isDark(Context context) {
        int mode = Config.themeMode();
        if (mode == MODE_LIGHT) return false;
        if (mode == MODE_DARK) return true;
        Context host = Config.hostContext();
        if (host != null) {
            Boolean ucDark = ucNightMode(host);
            if (ucDark != null) return ucDark;
        }
        Context c = host != null ? host : context;
        if (c == null) return false;
        try {
            int mask = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return mask == Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 直接读取 UC 自身的深浅色状态（k8.g.k().f("IsNightMode", false) 为 UC 全局权威开关）。 */
    private static Boolean ucNightMode(Context host) {
        ClassLoader cl = Actions.hostClassLoader();
        if (cl == null) cl = host.getClassLoader();
        try {
            Class<?> k = Class.forName("k8.g", true, cl);
            Object store = k.getMethod("k").invoke(null);
            Object v = store.getClass().getMethod("f", String.class, boolean.class)
                    .invoke(store, "IsNightMode", false);
            if (v instanceof Boolean) return (Boolean) v;
        } catch (Throwable ignored) {
        }
        try {
            Class<?> h = Class.forName("h62.a", true, cl);
            Object v = h.getMethod("e").invoke(null);
            if (v instanceof Boolean) return (Boolean) v;
        } catch (Throwable ignored) {
        }
        try {
            Class<?> r = Class.forName("com.uc.framework.resources.ResTools", true, cl);
            Object v = r.getMethod("isNightMode").invoke(null);
            if (v instanceof Boolean) return (Boolean) v;
        } catch (Throwable ignored) {
        }
        return null;
    }

    // 浅色配色（暖白 + UC 橙）
    private static final int L_BG = 0xFFF6F7F9;
    private static final int L_CARD = 0xFFFFFFFF;
    private static final int L_TEXT = 0xFF1A1D21;
    private static final int L_SUB = 0xFF7A828E;
    private static final int L_LINE = 0xFFF0F1F4;
    private static final int L_ACCENT = 0xFFFF6A00;
    private static final int L_ACCENT_START = 0xFFFF8A2A;
    private static final int L_ACCENT_END = 0xFFFF5F00;
    private static final int L_ACCENT_LIGHT = 0xFFFFF1E6;
    private static final int L_CHIP = 0xFFF7F8FA;
    private static final int L_CHIP_BORDER = 0xFFECEEF2;
    private static final int L_INPUT = 0xFFF4F5F7;
    private static final int L_TOGGLE_OFF = 0xFFD5D9DF;
    private static final int L_ICON_TITLE = 0xFF3A404A;
    private static final int L_RED = 0xFFE5484D;
    private static final int L_RED_BG = 0xFFFFF2F2;

    // 深色配色（炭黑 + 柔和橙）
    private static final int D_BG = 0xFF121316;
    private static final int D_CARD = 0xFF1E2025;
    private static final int D_TEXT = 0xFFF2F3F5;
    private static final int D_SUB = 0xFF9BA1AC;
    private static final int D_LINE = 0xFF2E3138;
    private static final int D_ACCENT = 0xFFFF8A3D;
    private static final int D_ACCENT_START = 0xFFFF9B4A;
    private static final int D_ACCENT_END = 0xFFFF6A00;
    private static final int D_ACCENT_LIGHT = 0xFF3A2A1E;
    private static final int D_CHIP = 0xFF262930;
    private static final int D_CHIP_BORDER = 0xFF353942;
    private static final int D_INPUT = 0xFF262930;
    private static final int D_TOGGLE_OFF = 0xFF3C414B;
    private static final int D_ICON_TITLE = 0xFFD8DCE3;
    private static final int D_RED = 0xFFFF6B6B;
    private static final int D_RED_BG = 0xFF3A2224;

    public static int bg(Context c) { return isDark(c) ? D_BG : L_BG; }
    public static int card(Context c) { return isDark(c) ? D_CARD : L_CARD; }
    public static int text(Context c) { return isDark(c) ? D_TEXT : L_TEXT; }
    public static int sub(Context c) { return isDark(c) ? D_SUB : L_SUB; }
    public static int line(Context c) { return isDark(c) ? D_LINE : L_LINE; }
    public static int accent(Context c) { return isDark(c) ? D_ACCENT : L_ACCENT; }
    public static int accentStart(Context c) { return isDark(c) ? D_ACCENT_START : L_ACCENT_START; }
    public static int accentEnd(Context c) { return isDark(c) ? D_ACCENT_END : L_ACCENT_END; }
    public static int accentLight(Context c) { return isDark(c) ? D_ACCENT_LIGHT : L_ACCENT_LIGHT; }
    public static int chip(Context c) { return isDark(c) ? D_CHIP : L_CHIP; }
    public static int chipBorder(Context c) { return isDark(c) ? D_CHIP_BORDER : L_CHIP_BORDER; }
    public static int input(Context c) { return isDark(c) ? D_INPUT : L_INPUT; }
    public static int toggleOff(Context c) { return isDark(c) ? D_TOGGLE_OFF : L_TOGGLE_OFF; }
    public static int iconTitle(Context c) { return isDark(c) ? D_ICON_TITLE : L_ICON_TITLE; }
    public static int red(Context c) { return isDark(c) ? D_RED : L_RED; }
    public static int redBg(Context c) { return isDark(c) ? D_RED_BG : L_RED_BG; }
    public static int whiteOrDarkText(Context c) { return isDark(c) ? 0xFFF2F3F5 : 0xFFFFFFFF; }
    public static int chevron(Context c) { return isDark(c) ? 0xFF6B7280 : 0xFFC4CAD4; }

    public static int dialogTheme(Context c) {
        return isDark(c)
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
    }
}
