package com.lzkyhc.ucslim;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 极简「我的」页：常用功能网格 + 核心精简开关，替代 UC 原版臃肿栏目。 */
public class MinePageView extends FrameLayout {
    private final Context context;
    private final LinearLayout content;
    private final Runnable configListener;
    private boolean updating;

    public MinePageView(Context context) {
        super(context);
        this.context = context;
        setBackgroundColor(Theme.bg(context));

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padH = Ui.dp(context, 14);
        content.setPadding(padH, Ui.statusBarHeight(context) + Ui.dp(context, 12), padH, Ui.dp(context, 74));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        configListener = new Runnable() {
            @Override
            public void run() {
                if (!updating) rebuild();
            }
        };
        rebuild();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Config.addListener(configListener);
        rebuild();
    }

    @Override
    protected void onDetachedFromWindow() {
        Config.removeListener(configListener);
        super.onDetachedFromWindow();
    }

    private void rebuild() {
        updating = true;
        setBackgroundColor(Theme.bg(context));
        content.removeAllViews();
        buildHero();
        buildToolsCard();
        buildSettingsCard();
        buildFooter();
        updating = false;
    }

    private void buildHero() {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.gradient(0xFFFF8A2A, 0xFFFF5F00, 24, context));
        card.setElevation(Ui.dp(context, 3));
        card.setPadding(Ui.dp(context, 16), Ui.dp(context, 16), Ui.dp(context, 14), Ui.dp(context, 16));

        FrameLayout avatar = new FrameLayout(context);
        avatar.setBackground(Ui.roundedStroke(0x33FFFFFF, 16, 0x55FFFFFF, 1, context));
        ImageView logo = new ImageView(context);
        logo.setImageDrawable(Ui.loadLogo(context, 36));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int lp = Ui.dp(context, 5);
        logo.setPadding(lp, lp, lp, lp);
        avatar.addView(logo, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        card.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(context, 54), Ui.dp(context, 54)));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 13);
        TextView title = new TextView(context);
        title.setText("UC 精简模式");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texts.addView(title);
        TextView sub = new TextView(context);
        sub.setText("已开启 " + FeatureRows.countEnabled() + "/" + FeatureRows.total() + " 项精简功能 · 修改即时生效");
        sub.setTextColor(0xD9FFFFFF);
        sub.setTextSize(11.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(context, 4);
        texts.addView(sub, slp);
        card.addView(texts, tlp);

        TextView settingsBtn = Ui.actionButton(context, "设置", false);
        settingsBtn.setTextColor(Color.WHITE);
        settingsBtn.setBackground(Ui.rounded(0x2EFFFFFF, 13, context));
        settingsBtn.setTextSize(13);
        settingsBtn.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Actions.openSettings(context);
            }
        });
        card.addView(settingsBtn, new LinearLayout.LayoutParams(Ui.dp(context, 54), Ui.dp(context, 34)));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(context, 12);
        content.addView(card, clp);
    }

    private void buildToolsCard() {
        LinearLayout card = Ui.card(context);
        card.setPadding(Ui.dp(context, 12), Ui.dp(context, 14), Ui.dp(context, 12), Ui.dp(context, 10));
        Ui.cardHeader(card, "常用功能", null, null);

        String[][] tools = {
                {"收藏", "ext:lp:lp_favor"},
                {"历史", "ext:history"},
                {"下载", "downloads"},
                {"书架", "ext:open_novelbox_bookshelf"},
                {"文件", "ext:file_management"},
                {"扫码", "ext:barcode"},
                {"隐私", "ext:setting:privacy"},
                {"UC设置", "uc_settings"}
        };
        int[] icons = {IconView.HEART, IconView.CLOCK, IconView.DOWNLOAD, IconView.BOOK,
                IconView.FOLDER, IconView.SCAN, IconView.SHIELD, IconView.SLIDERS};
        int[] colors = {0xFFFF4D6A, 0xFF2D6CFF, 0xFF00A862, 0xFFB7791F,
                0xFF00897B, 0xFF5C6BC0, 0xFFE1251B, 0xFFFF7A00};
        int[] bgs = {0xFFFFEEF1, 0xFFEEF3FF, 0xFFE8F8F1, 0xFFFFF6E8,
                0xFFE6F7F4, 0xFFEFF0FF, 0xFFFFEEEE, 0xFFFFF2E6};

        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 4; col++) {
                int idx = rowIdx * 4 + col;
                row.addView(toolItem(tools[idx][0], icons[idx], colors[idx], bgs[idx], tools[idx][1]),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Ui.dp(context, rowIdx == 0 ? 4 : 10);
            card.addView(row, rlp);
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(context, 12);
        content.addView(card, clp);
    }

    private View toolItem(final String label, int iconType, int color, int bgColor, final String cmd) {
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);

        item.addView(Ui.iconTile(context, iconType, color, bgColor, 44, 22, 14),
                new LinearLayout.LayoutParams(Ui.dp(context, 44), Ui.dp(context, 44)));

        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(Theme.text(context));
        tv.setTextSize(11.5f);
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(context, 6);
        item.addView(tv, tlp);

        item.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if ("uc_settings".equals(cmd)) {
                    Actions.openUcSettings(context);
                } else if ("downloads".equals(cmd)) {
                    Actions.openDownloads(context);
                } else if (cmd != null && !Actions.runExt(context, cmd)) {
                    Actions.toast(context, "当前版本不支持该快捷功能");
                }
            }
        });
        Ui.pressFeedback(item);
        return item;
    }

    private void buildSettingsCard() {
        LinearLayout card = Ui.card(context);
        Ui.cardHeader(card, "精简设置", null, "实时生效");
        FeatureRows.add(card, context, new FeatureRows.Source() {
            @Override
            public boolean get(String key) {
                return Config.getBool(key);
            }

            @Override
            public void set(String key, boolean value) {
                Config.set(context, key, value);
            }
        });
        Ui.addCard(content, card);

        Ui.addCard(content, new SearchCard(context, new SearchCard.Host() {
            @Override
            public String engine() {
                return Config.searchEngine();
            }

            @Override
            public void engine(String id) {
                if (NativeSearchBridge.setCurrentEngine(context, id)) {
                    Config.set(context, Config.KEY_SEARCH_ENGINE, id);
                } else {
                    Config.set(context, Config.KEY_SEARCH_ENGINE, SearchEngines.normalize(id));
                }
            }

            @Override
            public int themeMode() {
                return Config.themeMode();
            }

            @Override
            public void themeMode(int mode) {
                Config.set(context, Config.KEY_THEME_MODE, String.valueOf(mode));
                rebuild();
            }
        }));
    }

    private void buildFooter() {
        TextView footer = new TextView(context);
        footer.setText("UCSlim v" + BuildConfig.VERSION_NAME + " · 设置实时生效");
        footer.setTextColor(Theme.sub(context));
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 8));
        content.addView(footer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}
