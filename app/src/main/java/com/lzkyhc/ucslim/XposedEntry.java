package com.lzkyhc.ucslim;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class XposedEntry implements IXposedHookLoadPackage {
    private static final String TAG = "UCSlim";
    private static final Set<Class<?>> sResultHooked =
            Collections.synchronizedSet(new HashSet<Class<?>>());

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.UCMobile".equals(lpparam.packageName)
                && !"com.UCMobile.intl".equals(lpparam.packageName)) {
            return;
        }
        Actions.setHostClassLoader(lpparam.classLoader);
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Context ctx = (Context) param.args[0];
                    Config.init(ctx);
                    Log.i(TAG, "init v" + NativeCore.version() + " for UC " + Actions.versionCode(ctx)
                            + " native=" + NativeCore.isLoaded());
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "config init hook failed", t);
        }

        try {
            AdBlockHook.install(lpparam);
        } catch (Throwable t) {
            Log.w(TAG, "AdBlockHook install failed", t);
        }

        boolean mainProcess = lpparam.processName == null || lpparam.packageName.equals(lpparam.processName);
        if (!mainProcess) {
            return;
        }
        try {
            NavBarHook.install(lpparam);
        } catch (Throwable t) {
            Log.w(TAG, "NavBarHook install failed", t);
        }
        try {
            HomePageHook.install(lpparam);
        } catch (Throwable t) {
            Log.w(TAG, "HomePageHook install failed", t);
        }
        try {
            UserCenterHook.install(lpparam);
        } catch (Throwable t) {
            Log.w(TAG, "UserCenterHook install failed", t);
        }

        // 每个 Hook 独立 try/catch，避免某一个在特定系统版本签名变化时影响其余 Hook
        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lpparam.classLoader, "onResume",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!(param.thisObject instanceof Activity)) return;
                            Activity act = (Activity) param.thisObject;
                            if (!act.getClass().getName().startsWith("com.uc.")) return;
                            Actions.setCurrentActivity(act);
                            hookActivityResult(act.getClass());
                            Config.reloadThrottled(1500);
                            Config.syncNativeEngineIfNeeded();
                            Config.notifyListeners();
                        }
                    });
        } catch (Throwable t) {
            Log.w(TAG, "onResume hook failed", t);
        }

        try {
            XposedBridge.hookAllMethods(
                    XposedHelpers.findClass("android.app.Instrumentation", null),
                    "callActivityOnActivityResult", new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            dispatchResult(param.args);
                        }
                    });
        } catch (Throwable t) {
            Log.w(TAG, "instrumentation result hook failed", t);
        }

        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lpparam.classLoader,
                    "onNewIntent", Intent.class, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            handleIntentExtra((Intent) param.args[0]);
                        }
                    });
        } catch (Throwable t) {
            Log.w(TAG, "onNewIntent hook failed", t);
        }
        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lpparam.classLoader,
                    "onCreate", Bundle.class, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!(param.thisObject instanceof Activity)) return;
                            Activity act = (Activity) param.thisObject;
                            if (!act.getClass().getName().startsWith("com.uc.")) return;
                            hookActivityResult(act.getClass());
                            handleIntentExtra(act.getIntent());
                        }
                    });
        } catch (Throwable t) {
            Log.w(TAG, "onCreate hook failed", t);
        }
        // 主题同步：UC 切换浅色/深色模式时通知所有注入视图重建
        try {
            Class<?> themeCls = XposedHelpers.findClass("com.uc.uidl.bridge.MessagePackerController",
                    lpparam.classLoader);
            XposedBridge.hookAllMethods(themeCls, "sendMessage", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length > 0 && param.args[0] instanceof Integer
                            && (Integer) param.args[0] == 1160) {
                        Config.notifyListeners();
                    }
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "theme message hook failed", t);
        }
        try {
            Class<?> store = XposedHelpers.findClass("k8.g", lpparam.classLoader);
            XposedBridge.hookAllMethods(store, "D", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length > 0 && param.args[0] instanceof Map
                            && ((Map<?, ?>) param.args[0]).containsKey("IsNightMode")) {
                        Config.notifyListeners();
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Class<?> helper = XposedHelpers.findClass("h62.a", lpparam.classLoader);
            XposedBridge.hookAllMethods(helper, "a", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Config.notifyListeners();
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod("android.app.Activity", lpparam.classLoader,
                    "onConfigurationChanged", android.content.res.Configuration.class,
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (param.thisObject instanceof Activity
                                    && param.thisObject.getClass().getName().startsWith("com.uc.")) {
                                Config.notifyListeners();
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
        Log.i(TAG, "hooks installed for " + lpparam.packageName);
    }

    private static void handleIntentExtra(Intent intent) {
        if (intent == null) return;
        String eff = intent.getStringExtra("ucslim_effective");
        if (eff != null) {
            intent.removeExtra("ucslim_effective");
            Config.applyExternal(eff);
        }
    }

    /** 对具体 Activity 类（含 UC 子类重写）挂载 onActivityResult，避免未调用 super 时漏接结果。 */
    private static void hookActivityResult(Class<?> cls) {
        if (cls == null || !sResultHooked.add(cls)) return;
        try {
            XposedBridge.hookAllMethods(cls, "onActivityResult", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    dispatchResult(param.args);
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "onActivityResult hook failed for " + cls.getName(), t);
        }
    }

    private static void dispatchResult(Object[] args) {
        for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof Integer && i + 2 < args.length && args[i + 1] instanceof Integer) {
                int req = (Integer) args[i];
                int rc = (Integer) args[i + 1];
                Intent data = args[i + 2] instanceof Intent ? (Intent) args[i + 2] : null;
                if (req == LinkEditDialog.REQ_PICK_ICON) {
                    LinkEditDialog.handleActivityResult(req, rc, data);
                    return;
                }
                if (req == Actions.REQ_SETTINGS && data != null) {
                    String eff = data.getStringExtra(Config.EXTRA_EFFECTIVE);
                    if (eff != null) Config.applyExternal(eff);
                    return;
                }
            }
        }
    }
}
