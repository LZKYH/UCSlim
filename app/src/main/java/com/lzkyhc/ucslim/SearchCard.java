package com.lzkyhc.ucslim;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * 搜索与外观设置卡片：
 * - 搜索引擎：合并 UC 浏览器 CMS 下发的原生引擎与内置常用引擎，选择后同步 UC 原生引擎设置；
 * - 主题模式：默认跟随浏览器原生浅色/深色模式，支持手动覆盖；
 * - 搜索记录由 UC 原生搜索界面自动保存与展示，不再维护重复历史。
 */
final class SearchCard extends LinearLayout {
    interface Host {
        String engine();
        void engine(String id);
        int themeMode();
        void themeMode(int mode);
    }

    private final Context context;
    private final Host host;

    SearchCard(Context context, Host host) {
        super(context);
        this.context = context;
        this.host = host;
        setOrientation(VERTICAL);
        setBackground(Ui.roundedStroke(Theme.card(context), 22, Theme.line(context), 1, context));
        setElevation(Ui.dp(context, 2));
        setPadding(Ui.dp(context, 16), Ui.dp(context, 14), Ui.dp(context, 16), Ui.dp(context, 14));
        render();
    }

    void render() {
        removeAllViews();
        Ui.cardHeader(this, "搜索与外观", "原生搜索引擎同步 · 主题跟随浏览器", null);
        addView(engineRow());
        addView(Ui.divider(context, 45));
        addView(themeRow());

        TextView hint = new TextView(context);
        hint.setText("点击主页搜索框直接进入 UC 原生搜索界面，搜索记录与热搜榜由 UC 原生维护并同步显示。");
        hint.setTextColor(Theme.sub(context));
        hint.setTextSize(11);
        hint.setLineSpacing(0, 1.15f);
        LayoutParams hlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.leftMargin = Ui.dp(context, 45);
        hlp.topMargin = Ui.dp(context, 8);
        addView(hint, hlp);
    }

    private View engineRow() {
        LinearLayout row = settingRow(
                IconView.SEARCH, Theme.accent(context), Theme.accentLight(context),
                "搜索引擎", "与 UC 原生搜索界面保持同步",
                SearchEngines.displayLabel(context, host.engine()));
        row.setOnClickListener(v -> pickEngine());
        return row;
    }

    private View themeRow() {
        String[] labels = {"跟随浏览器", "浅色模式", "深色模式"};
        int mode = host.themeMode();
        LinearLayout row = settingRow(
                IconView.SPARKLE, 0xFF7B61FF, Theme.accentLight(context),
                "外观主题", "跟随 UC 浅色/深色模式自动切换",
                labels[mode >= 0 && mode < labels.length ? mode : 0]);
        row.setOnClickListener(v -> pickTheme(labels));
        return row;
    }

    private LinearLayout settingRow(int icon, int iconColor, int iconBg,
                                    String title, String subtitle, String valueText) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(context, 10), 0, Ui.dp(context, 10));
        row.addView(Ui.iconTile(context, icon, iconColor, iconBg, 34, 18, 10));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        LayoutParams tlp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 11);
        tlp.rightMargin = Ui.dp(context, 8);
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextColor(Theme.text(context));
        tv.setTextSize(14.5f);
        tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texts.addView(tv);
        TextView sv = new TextView(context);
        sv.setText(subtitle);
        sv.setTextColor(Theme.sub(context));
        sv.setTextSize(11);
        LayoutParams slp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(context, 2);
        texts.addView(sv, slp);
        row.addView(texts, tlp);

        TextView value = new TextView(context);
        value.setText(valueText);
        value.setTextColor(Theme.accent(context));
        value.setTextSize(12);
        value.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        value.setBackground(Ui.rounded(context, Theme.accentLight(context), 9, 0, 0));
        value.setPadding(Ui.dp(context, 9), Ui.dp(context, 5), Ui.dp(context, 9), Ui.dp(context, 5));
        row.addView(value);

        IconView arrow = new IconView(context, IconView.CHEVRON, Theme.chevron(context));
        LayoutParams alp = new LayoutParams(Ui.dp(context, 13), Ui.dp(context, 13));
        alp.leftMargin = Ui.dp(context, 5);
        row.addView(arrow, alp);

        Ui.pressFeedback(row);
        return row;
    }

    private void pickEngine() {
        List<SearchEngines.Item> items = SearchEngines.all(context);
        String[] labels = new String[items.size()];
        int checked = 0;
        String current = host.engine();
        for (int i = 0; i < items.size(); i++) {
            SearchEngines.Item it = items.get(i);
            labels[i] = it.label;
            if (it.id.equals(current)) checked = i;
        }
        final List<SearchEngines.Item> choices = items;
        Ui.singleChoice(context, "选择搜索引擎", labels, checked,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which < 0 || which >= choices.size()) return;
                        SearchEngines.Item picked = choices.get(which);
                        if (!picked.id.equals(host.engine())) {
                            host.engine(picked.id);
                            Actions.toast(context, "已切换为 " + picked.label);
                        }
                        dialog.dismiss();
                        render();
                    }
                });
    }

    private void pickTheme(final String[] labels) {
        final int current = host.themeMode();
        Ui.singleChoice(context, "外观主题", labels, current,
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which != current) {
                            host.themeMode(which);
                            Actions.toast(context, "已切换为 " + labels[which]);
                        }
                        dialog.dismiss();
                        render();
                    }
                });
    }
}
