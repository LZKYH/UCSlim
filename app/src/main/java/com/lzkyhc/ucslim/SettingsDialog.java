package com.lzkyhc.ucslim;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

/**
 * LSPatch / NPatch 嵌入模式下的进程内设置面板：
 * 模块未作为独立应用安装（或独立设置页不可用）时，直接在 UC 进程内弹出原生设置界面，修改即时生效。
 * 与独立设置页共用 FeatureRows / SearchCard / QuickLinksCard，行为与视觉完全一致。
 */
final class SettingsDialog {
    private static SettingsDialog sCurrent;

    private final Context context;
    private final Dialog dialog;
    private final LinearLayout root;
    private final LinearLayout content;
    private final Runnable themeListener = new Runnable() {
        @Override
        public void run() {
            build();
        }
    };

    private SettingsDialog(Context context) {
        this.context = context;
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.rounded(context, Theme.bg(context), 22, 0, 0));
        // 按圆角轮廓裁剪子 View，避免滚动列表底部凸出卡片圆角
        root.setClipToOutline(true);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(context, 18), Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 12));

        ImageView logo = new ImageView(context);
        logo.setImageDrawable(Ui.loadLogo(context, 34));
        header.addView(logo, new LinearLayout.LayoutParams(Ui.dp(context, 34), Ui.dp(context, 34)));

        LinearLayout titleBox = new LinearLayout(context);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tblp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tblp.leftMargin = Ui.dp(context, 11);
        TextView title = new TextView(context);
        title.setText("UCSlim 设置");
        title.setTextColor(Theme.text(context));
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titleBox.addView(title);
        TextView verSub = new TextView(context);
        verSub.setText("v" + BuildConfig.VERSION_NAME + " · 修改即时生效");
        verSub.setTextColor(Theme.sub(context));
        verSub.setTextSize(11);
        titleBox.addView(verSub);
        header.addView(titleBox, tblp);

        TextView close = new TextView(context);
        close.setText("关闭");
        close.setTextColor(Theme.accent(context));
        close.setTextSize(13);
        close.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Ui.rounded(context, Theme.accentLight(context), 12, 0, 0));
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        Ui.pressFeedback(close);
        header.addView(close, new LinearLayout.LayoutParams(Ui.dp(context, 58), Ui.dp(context, 32)));
        root.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View divider = new View(context);
        divider.setBackgroundColor(Theme.line(context));
        root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 1)));

        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 18));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        dialog.setContentView(root);
        build();
    }

    private void layoutWindow() {
        Window w = dialog.getWindow();
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(0.45f);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.gravity = Gravity.CENTER;
        lp.width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.94f);
        lp.height = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.86f);
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        w.setAttributes(lp);
        w.setLayout(lp.width, lp.height);
    }

    static void show(Context context) {
        dismissCurrent();
        try {
            SettingsDialog d = new SettingsDialog(context);
            sCurrent = d;
            d.dialog.setOnDismissListener(dialogInterface -> {
                Config.removeListener(d.themeListener);
                if (sCurrent == d) sCurrent = null;
            });
            Config.addListener(d.themeListener);
            d.dialog.show();
            d.layoutWindow();
        } catch (Throwable t) {
            Actions.toast(context, "打开设置失败");
        }
    }

    static void dismissCurrent() {
        if (sCurrent != null) {
            try {
                sCurrent.dialog.dismiss();
            } catch (Throwable ignored) {
            }
            sCurrent = null;
        }
    }

    private void build() {
        root.setBackground(Ui.rounded(context, Theme.bg(context), 22, 0, 0));
        content.removeAllViews();

        LinearLayout core = Ui.card(context);
        Ui.cardHeader(core, "功能开关", "修改后立即生效，无需重启浏览器", "实时生效");
        FeatureRows.add(core, context, new FeatureRows.Source() {
            @Override
            public boolean get(String key) {
                return Config.getBool(key);
            }

            @Override
            public void set(String key, boolean value) {
                Config.set(context, key, value);
            }
        });
        Ui.addCard(content, core);

        Ui.addCard(content, new SearchCard(context, new SearchCard.Host() {
            @Override
            public String engine() {
                return Config.searchEngine();
            }

            @Override
            public void engine(String id) {
                String norm = SearchEngines.normalize(id);
                if (NativeSearchBridge.setCurrentEngine(context, id)) {
                    Config.set(context, Config.KEY_SEARCH_ENGINE, id);
                } else {
                    Config.set(context, Config.KEY_SEARCH_ENGINE, norm);
                }
            }

            @Override
            public int themeMode() {
                return Config.themeMode();
            }

            @Override
            public void themeMode(int mode) {
                Config.set(context, Config.KEY_THEME_MODE, String.valueOf(mode));
                build();
            }
        }));

        Ui.addCard(content, new QuickLinksCard(context, new QuickLinksCard.Host() {
            @Override
            public JSONArray read() {
                return Config.getQuickLinks();
            }

            @Override
            public void write(JSONArray arr) {
                Config.set(context, Config.KEY_QUICK_LINKS, arr.toString());
            }

            @Override
            public void pickIcon() {
                Actions.pickIconFromGallery(context);
            }
        }));

        buildFooter();
    }

    private void buildFooter() {
        TextView reset = Ui.actionButton(context, "恢复全部默认设置", false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.confirm(context, "恢复默认设置",
                        "确定将所有功能开关、搜索设置与快捷网址恢复为默认状态吗？", "恢复默认",
                        new Runnable() {
                            @Override
                            public void run() {
                                Config.applyExternal(Config.defaultsJson());
                                build();
                            }
                        });
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 44));
        rlp.bottomMargin = Ui.dp(context, 10);
        content.addView(reset, rlp);

        TextView ver = new TextView(context);
        ver.setText("UCSlim v" + BuildConfig.VERSION_NAME
                + (NativeCore.isLoaded() ? " · Rust 核心 " + NativeCore.version() : " · Java 兼容模式"));
        ver.setTextColor(Theme.sub(context));
        ver.setTextSize(11);
        ver.setGravity(Gravity.CENTER);
        content.addView(ver, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}