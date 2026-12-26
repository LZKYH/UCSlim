package com.lzkyhc.ucslim;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;

public final class Actions {
    private static final String TAG = "UCSlim";
    public static final int REQ_SETTINGS = 10086;
    private static ClassLoader sHostLoader;
    private static WeakReference<Activity> sCurrentActivity;

    private Actions() {
    }

    public static void setHostClassLoader(ClassLoader cl) {
        sHostLoader = cl;
    }

    public static ClassLoader hostClassLoader() {
        return sHostLoader;
    }

    public static void setCurrentActivity(Activity activity) {
        sCurrentActivity = activity == null ? null : new WeakReference<>(activity);
    }

    public static Activity currentActivity() {
        Activity a = sCurrentActivity == null ? null : sCurrentActivity.get();
        return a != null && !a.isFinishing() ? a : null;
    }

    /** 模块是否作为独立应用安装（LSPosed 场景）；LSPatch/NPatch 嵌入模式下返回 false。 */
    public static boolean isModuleInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("com.lzkyhc.ucslim", 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void toast(Context context, String msg) {
        try {
            Toast.makeText(context.getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    public static void openUrl(Context context, String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                // 直接指定 UC 主 Activity，避免系统弹出「打开方式」选择框
                i.setClassName(context.getPackageName(), "com.uc.browser.InnerUCMobile");
                context.startActivity(i);
            } catch (Throwable t) {
                i.setComponent(null);
                i.setPackage(context.getPackageName());
                context.startActivity(i);
            }
        } catch (Throwable t) {
            toast(context, "无法打开链接");
        }
    }

    /** 打开 UC 浏览器原生搜索界面（含原生搜索历史与热搜榜）。 */
    public static boolean openNativeSearch(Context context, String keyword) {
        return NativeSearchBridge.openSearch(context, keyword);
    }

    /** 调用 UC 内置 ext 指令分发器（19.3.x 为 com.uc.browser.core.extcmd.b.u，旧版为 j22.c.b）。 */
    public static boolean runExt(Context context, String cmd) {
        if (context == null || cmd == null) return false;
        ClassLoader cl = sHostLoader != null ? sHostLoader : context.getClassLoader();
        try {
            Class<?> jCls = Class.forName("vj2.j", true, cl);
            Class<?> bCls = Class.forName("com.uc.browser.core.extcmd.b", true, cl);
            Class<?> wwCls = Class.forName("com.uc.browser.webwindow.WebWindow", true, cl);
            Object inst = bCls.getDeclaredConstructor(jCls).newInstance(new Object[]{null});
            Method m = bCls.getMethod("u", wwCls, String.class, String.class, Context.class, int.class);
            Object res = m.invoke(inst, null, cmd, cmd, context, 1);
            if (res instanceof Boolean) return (Boolean) res;
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "runExt u failed: " + cmd + " " + t);
        }
        try {
            Class<?> c = Class.forName("j22.c", true, cl);
            Object inst = c.getDeclaredConstructor().newInstance();
            Method m = c.getMethod("b", Context.class, String.class);
            Object res = m.invoke(inst, context, cmd);
            if (res instanceof Boolean) return (Boolean) res;
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "runExt failed: " + cmd + " " + t);
            return false;
        }
    }

    /** 调起 UC 原生扫码（ext:barcode）。 */
    public static boolean openScanner(Context context) {
        if (runExt(context, "ext:barcode")) return true;
        toast(context, "当前版本不支持原生扫码");
        return false;
    }

    /**
     * 在浏览器进程内调起相册选择自定义图标。
     * 结果由 XposedEntry 的 onActivityResult Hook 转发给 LinkEditDialog。
     */
    public static void pickIconFromGallery(Context context) {
        Activity act = currentActivity();
        if (act == null || act.isFinishing()) {
            toast(context, "请先返回浏览器页面再选择图片");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            act.startActivityForResult(Intent.createChooser(intent, "选择图标"), LinkEditDialog.REQ_PICK_ICON);
        } catch (Throwable t) {
            toast(context, "无法打开相册");
        }
    }

    public static int versionCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionCode;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 打开 UC 自带的设置页（MessagePackerController 消息 1090 / 9）。 */
    public static void openUcSettings(Context context) {
        try {
            ClassLoader cl = sHostLoader != null ? sHostLoader : context.getClassLoader();
            Class<?> c = Class.forName("com.uc.uidl.bridge.MessagePackerController", true, cl);
            Object inst = c.getMethod("getInstance").invoke(null);
            Method m = c.getMethod("sendMessage", int.class);
            Object r = m.invoke(inst, 1090);
            if (!Boolean.FALSE.equals(r)) return;
            Object r2 = m.invoke(inst, 9);
            if (!Boolean.FALSE.equals(r2)) return;
        } catch (Throwable t) {
            Log.w(TAG, "openUcSettings reflect failed", t);
        }
        if (!runExt(context, "ext:help_opensetting")) {
            toast(context, "当前版本不支持该快捷功能");
        }
    }

    /** 打开 UC 下载管理页（发送 Message what=1182）。 */
    public static void openDownloads(Context context) {
        try {
            ClassLoader cl = sHostLoader != null ? sHostLoader : context.getClassLoader();
            Class<?> c = Class.forName("com.uc.uidl.bridge.MessagePackerController", true, cl);
            Object inst = c.getMethod("getInstance").invoke(null);
            android.os.Message msg = android.os.Message.obtain();
            msg.what = 1182;
            msg.arg1 = 0;
            msg.arg2 = 0;
            Method m = c.getMethod("sendMessage", android.os.Message.class);
            m.invoke(inst, msg);
            return;
        } catch (Throwable t) {
            Log.w(TAG, "openDownloads failed", t);
        }
        toast(context, "当前版本不支持该快捷功能");
    }

    public static void openSettings(Context context) {
        // LSPatch / NPatch 嵌入模式下模块未安装，或独立设置页被禁用/不可解析时，
        // 直接在当前进程弹出原生设置面板。
        // 注意：部分 ROM（MIUI/Thanox）启动不存在的 Activity 只返回错误码而不抛异常，
        // 因此必须先用 PackageManager 解析校验，不能只依赖 try/catch 降级。
        if (!isModuleInstalled(context) || !settingsActivityResolvable(context)) {
            SettingsDialog.show(context);
            return;
        }
        try {
            Intent i = new Intent();
            i.setClassName("com.lzkyhc.ucslim", "com.lzkyhc.ucslim.SettingsActivity");
            try {
                i.putExtra(Config.EXTRA_EFFECTIVE, Config.exportEffective());
            } catch (Throwable ignored) {
            }
            Activity act = currentActivity();
            if (act != null) {
                act.startActivityForResult(i, REQ_SETTINGS);
            } else {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
            }
        } catch (Throwable t) {
            // 独立设置页不可用时降级为进程内设置面板
            SettingsDialog.show(context);
        }
    }

    private static boolean settingsActivityResolvable(Context context) {
        try {
            Intent i = new Intent();
            i.setClassName("com.lzkyhc.ucslim", "com.lzkyhc.ucslim.SettingsActivity");
            return context.getPackageManager().resolveActivity(i, 0) != null;
        } catch (Throwable t) {
            return false;
        }
    }
}
