package com.lzkyhc.ucslim;

import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * 去广告：广告域名/URL 规则由 Rust 核心提供；
 * 覆盖开屏广告、Noah 资讯流广告卡片、WebView 与 OkHttp 广告请求。
 */
final class AdBlockHook {
    private static final String TAG = "UCSlim";

    private static final String[] BLOCK_CSS_SELECTORS = {
            "ins.adsbygoogle", ".adsbygoogle", "[data-ad]", "[data-ad-slot]",
            "iframe[src*=\"doubleclick\"]", "iframe[src*=\"alimama\"]",
            ".ad-banner", ".ad_banner", ".advert", ".advertisement",
            "[id^=\"ad_\"]", "[id$=\"_ad\"]", "[class^=\"ad-\"]", "[class*=\" ad-\"]"
    };

    private static volatile String sLastBlocked;
    private static volatile long sLastBlockedTime;
    private static final String BLOCK_CSS_JS = buildCssJs();

    private static String buildCssJs() {
        StringBuilder css = new StringBuilder("(function(){var s=document.createElement('style');s.innerHTML='");
        for (int i = 0; i < BLOCK_CSS_SELECTORS.length; i++) {
            if (i > 0) css.append(',');
            css.append(BLOCK_CSS_SELECTORS[i]).append("{display:none!important}");
        }
        return css.append("';document.documentElement.appendChild(s);})()").toString();
    }

    private AdBlockHook() {
    }

    static boolean isAdHost(String host) {
        return NativeCore.isAdHost(host == null ? "" : host);
    }

    static boolean isAdUrl(String url) {
        return NativeCore.isAdUrl(url == null ? "" : url);
    }

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        hookSplash(lpparam);
        hookNoahAds(lpparam.classLoader);
        hookWebView(lpparam.classLoader);
        hookOkHttp(lpparam.classLoader);
    }

    /** 隐藏 Noah 信息流广告卡片与原生广告视图（类名已对 UC 19.3.8 dex 核实）。 */
    private static void hookNoahAds(ClassLoader cl) {
        String[] classes = {
                "com.noah.api.NativeAdView",
                "com.noah.remote.AdView"
        };
        for (String name : classes) {
            try {
                Class<?> c = XposedHelpers.findClass(name, cl);
                XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (!(param.thisObject instanceof View)) return;
                        final View v = (View) param.thisObject;
                        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                            @Override
                            public void onViewAttachedToWindow(View view) {
                                hideAdItem(view);
                            }

                            @Override
                            public void onViewDetachedFromWindow(View view) {
                            }
                        });
                        if (v.isAttachedToWindow()) hideAdItem(v);
                    }
                });
            } catch (Throwable ignored) {
            }
        }
    }

    private static void hideAdItem(View adView) {
        if (adView == null || !Config.getBool(Config.KEY_AD_BLOCK)) return;
        try {
            View target = adView;
            android.view.ViewParent p = adView.getParent();
            while (p instanceof ViewGroup) {
                ViewGroup vg = (ViewGroup) p;
                String pn = vg.getClass().getName();
                if (vg instanceof android.widget.AbsListView
                        || pn.contains("RecyclerView")
                        || pn.contains("ListView")) {
                    break;
                }
                target = vg;
                p = vg.getParent();
                if (target.getParent() == null) break;
            }
            target.setVisibility(View.GONE);
            ViewGroup.LayoutParams lp = target.getLayoutParams();
            if (lp != null && lp.height != 0) {
                lp.height = 0;
                target.setLayoutParams(lp);
            }
        } catch (Throwable t) {
            Log.w(TAG, "hide feed ad failed", t);
        }
    }

    /** 跳过开屏广告：不依赖混淆字段名，扫描字段找出带 o8() 的控制器并调用。 */
    private static void hookSplash(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            final Class<?> c = XposedHelpers.findClass(
                    "com.uc.browser.splashscreen.SplashWindow", lpparam.classLoader);
            XposedBridge.hookAllConstructors(c, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                    try {
                        final View v = (View) param.thisObject;
                        v.setVisibility(View.GONE);
                        Runnable skip = new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    for (Field f : c.getDeclaredFields()) {
                                        if (!View.class.isAssignableFrom(f.getType())) continue;
                                        f.setAccessible(true);
                                        Object o = f.get(v);
                                        if (o == null) continue;
                                        for (Field sf : o.getClass().getDeclaredFields()) {
                                            sf.setAccessible(true);
                                            Object ctrl = sf.get(o);
                                            if (ctrl == null) continue;
                                            try {
                                                Method m = ctrl.getClass().getMethod("o8");
                                                m.invoke(ctrl);
                                                Log.i(TAG, "splash ad skipped");
                                                return;
                                            } catch (NoSuchMethodException ignored) {
                                            }
                                        }
                                    }
                                } catch (Throwable t) {
                                    Log.d(TAG, "skip splash failed", t);
                                }
                            }
                        };
                        v.post(skip);
                        v.postDelayed(skip, 150);
                    } catch (Throwable t) {
                        Log.w(TAG, "splash hook error", t);
                    }
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "SplashWindow not found");
        }
    }

    private static void hookWebView(ClassLoader cl) {
        // 每个签名独立 try/catch，避免单个重载不存在时跳过后续所有 Hook
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", String.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) { blockSystemLoadUrl(param); }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", String.class, java.util.Map.class, new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) { blockSystemLoadUrl(param); }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebViewClient.class, "shouldInterceptRequest",
                    WebView.class, WebResourceRequest.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.KEY_AD_BLOCK) || param.getResult() != null) return;
                            try {
                                WebResourceRequest req = (WebResourceRequest) param.args[1];
                                if (req != null && isAdHost(req.getUrl().getHost())) param.setResult(emptyResponse());
                            } catch (Throwable ignored) {
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebViewClient.class, "shouldInterceptRequest",
                    WebView.class, String.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.KEY_AD_BLOCK) || param.getResult() != null) return;
                            String url = (String) param.args[1];
                            if (isAdUrl(url)) param.setResult(emptyResponse());
                        }
                    });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebViewClient.class, "shouldOverrideUrlLoading",
                    WebView.class, WebResourceRequest.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                            try {
                                WebResourceRequest req = (WebResourceRequest) param.args[1];
                                if (req != null && isAdUrl(req.getUrl().toString())) param.setResult(true);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebViewClient.class, "shouldOverrideUrlLoading",
                    WebView.class, String.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                            String url = (String) param.args[1];
                            if (isAdUrl(url)) param.setResult(true);
                        }
                    });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(WebViewClient.class, "onPageFinished",
                    WebView.class, String.class, new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam param) {
                            if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                            try {
                                WebView wv = (WebView) param.args[0];
                                String url = (String) param.args[1];
                                if (wv == null || isAdUrl(url)) return;
                                wv.evaluateJavascript(BLOCK_CSS_JS, null);
                            } catch (Throwable ignored) {
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
        hookU4WebView(cl);
    }

    private static void blockSystemLoadUrl(XC_MethodHook.MethodHookParam param) {
        if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
        String url = param.args[0] instanceof String ? (String) param.args[0] : null;
        if (isAdUrl(url)) param.setResult(null);
    }

    /** UC 自研 U4 内核 WebView 与 WebViewClient 拦截。 */
    private static void hookU4WebView(ClassLoader cl) {
        try {
            Class<?> ucWv = XposedHelpers.findClass("com.uc.webview.export.WebView", cl);
            XposedBridge.hookAllMethods(ucWv, "loadUrl", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam param) {
                    if (param.args.length > 0 && param.args[0] instanceof String) blockSystemLoadUrl(param);
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Class<?> clientCls = XposedHelpers.findClass("com.uc.webview.export.WebViewClient", cl);
            Class<?> u4RespCls = XposedHelpers.findClass("com.uc.webview.export.WebResourceResponse", cl);
            XposedBridge.hookAllMethods(clientCls, "shouldInterceptRequest", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    if (!Config.getBool(Config.KEY_AD_BLOCK) || param.getResult() != null) return;
                    try {
                        if (!(param.method instanceof Method)) return;
                        Class<?> retType = ((Method) param.method).getReturnType();
                        if (retType == void.class) return;
                        String url = extractUrlFromArgs(param.args);
                        if (url == null || !isAdUrl(url)) {
                            String host = extractHostFromArgs(param.args);
                            if (host == null || !isAdHost(host)) return;
                        }
                        Object resp = XposedHelpers.newInstance(u4RespCls,
                                new Class[]{String.class, String.class, java.io.InputStream.class},
                                new Object[]{"text/plain", "utf-8", new ByteArrayInputStream(new byte[0])});
                        if (retType.isInstance(resp)) param.setResult(resp);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Class<?> clientCls = XposedHelpers.findClass("com.uc.webview.export.WebViewClient", cl);
            XposedBridge.hookAllMethods(clientCls, "shouldOverrideUrlLoading", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                    try {
                        String url = extractUrlFromArgs(param.args);
                        if (url != null && isAdUrl(url)) param.setResult(true);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            Class<?> clientCls = XposedHelpers.findClass("com.uc.webview.export.WebViewClient", cl);
            XposedBridge.hookAllMethods(clientCls, "onPageFinished", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam param) {
                    if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
                    try {
                        if (param.args.length < 2 || !(param.args[0] instanceof View)) return;
                        String url = param.args[1] instanceof String ? (String) param.args[1] : null;
                        if (isAdUrl(url)) return;
                        injectCss(param.args[0]);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    /**
     * 注入去广告 CSS。
     * U4 内核 WebView 不继承 android.webkit.WebView，需按方法名反射调用 evaluateJavascript。
     */
    private static void injectCss(Object webView) {
        if (webView instanceof WebView) {
            ((WebView) webView).evaluateJavascript(BLOCK_CSS_JS, null);
            return;
        }
        try {
            Method m = webView.getClass().getMethod("evaluateJavascript", String.class, android.webkit.ValueCallback.class);
            m.invoke(webView, BLOCK_CSS_JS, null);
        } catch (Throwable ignored) {
        }
    }

    private static String extractUrlFromArgs(Object[] args) {
        for (Object a : args) {
            if (a == null) continue;
            if (a instanceof String) {
                String s = (String) a;
                if (s.startsWith("http")) return s;
            } else if (a instanceof android.net.Uri) {
                return a.toString();
            } else if (a.getClass().getSimpleName().contains("WebResourceRequest")) {
                try {
                    Object u = a.getClass().getMethod("getUrl").invoke(a);
                    if (u != null) return u.toString();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static String extractHostFromArgs(Object[] args) {
        for (Object a : args) {
            if (a != null && a.getClass().getSimpleName().contains("WebResourceRequest")) {
                try {
                    Object u = a.getClass().getMethod("getUrl").invoke(a);
                    if (u != null) {
                        Object h = u.getClass().getMethod("getHost").invoke(u);
                        if (h != null) return String.valueOf(h);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static WebResourceResponse emptyResponse() {
        WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8",
                new ByteArrayInputStream(new byte[0]));
        try {
            r.setStatusCodeAndReasonPhrase(204, "No Content");
        } catch (Throwable ignored) {
        }
        return r;
    }

    private static void hookOkHttp(ClassLoader cl) {
        // UC 19.3.8 使用 okhttp3.RealCall（已核实 dex 中不存在 internal.connection.RealCall）
        try {
            Class<?> c = XposedHelpers.findClass("okhttp3.RealCall", cl);
            XposedBridge.hookAllMethods(c, "execute", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    checkOkHttpCall(param);
                }
            });
            XposedBridge.hookAllMethods(c, "enqueue", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    checkOkHttpCall(param);
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static void checkOkHttpCall(XC_MethodHook.MethodHookParam param) {
        if (!Config.getBool(Config.KEY_AD_BLOCK)) return;
        try {
            Object call = param.thisObject;
            Object request = null;
            try {
                Field f = call.getClass().getDeclaredField("originalRequest");
                f.setAccessible(true);
                request = f.get(call);
            } catch (Throwable ignored) {
            }
            if (request == null) {
                try {
                    request = call.getClass().getMethod("request").invoke(call);
                } catch (Throwable ignored) {
                }
            }
            if (request == null) return;
            Object url = request.getClass().getMethod("url").invoke(request);
            Object host = url.getClass().getMethod("host").invoke(url);
            if (host != null && isAdHost(String.valueOf(host))) {
                String h = String.valueOf(host);
                param.setThrowable(new IOException("UCSlim blocked ad request: " + h));
                long now = System.currentTimeMillis();
                if (!h.equals(sLastBlocked) || now - sLastBlockedTime > 2000) {
                    sLastBlocked = h;
                    sLastBlockedTime = now;
                    Log.d(TAG, "blocked ad: " + h);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
