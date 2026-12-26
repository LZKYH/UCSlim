package com.lzkyhc.ucslim;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 快捷网址管理卡片：独立设置页与进程内设置面板共用同一套渲染与交互，
 * 消除两处重复代码并保证行为一致（编辑、删除二次确认、恢复默认、数量上限）。
 */
final class QuickLinksCard extends LinearLayout {
    interface Host {
        JSONArray read();

        void write(JSONArray arr);

        void pickIcon();
    }

    private final Context context;
    private final Host host;

    QuickLinksCard(Context context, Host host) {
        super(context);
        this.context = context;
        this.host = host;
        setOrientation(VERTICAL);
        setBackground(Ui.roundedStroke(Theme.card(context), 22, Theme.line(context), 1, context));
        setElevation(Ui.dp(context, 2));
        setPadding(Ui.dp(context, 16), Ui.dp(context, 14), Ui.dp(context, 16), Ui.dp(context, 10));
        render();
    }

    void render() {
        removeAllViews();
        final JSONArray arr = host.read();
        final int count = Math.min(arr.length(), Config.MAX_QUICK_LINKS);
        Ui.cardHeader(this, "简洁主页 · 快捷网址",
                "点击条目可编辑名称、网址与图标，支持上传自定义图标",
                count + "/" + Config.MAX_QUICK_LINKS);

        if (count == 0) {
            TextView empty = new TextView(context);
            empty.setText("暂无快捷网址，点击下方「添加网址」创建");
            empty.setTextColor(Theme.sub(context));
            empty.setTextSize(13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(context, 20), 0, Ui.dp(context, 20));
            addView(empty, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            for (int i = 0; i < count; i++) {
                final int index = i;
                final JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                addView(linkRow(index, o), new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                if (i < count - 1) addView(Ui.divider(context, 52));
            }
        }
        addView(actions(), actionsParams());
    }

    private View linkRow(final int index, final JSONObject o) {
        final String name = o.optString("name", "链接");
        String url = o.optString("url", "");

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(context, 10), 0, Ui.dp(context, 10));

        FaviconView icon = new FaviconView(context, 40);
        icon.bind(name, url, o.optString("icon", ""), o.optString("iconData", ""));
        row.addView(icon, new LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        LayoutParams tlp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 12);
        tlp.rightMargin = Ui.dp(context, 6);
        TextView tv = new TextView(context);
        tv.setText(name);
        tv.setTextColor(Theme.text(context));
        tv.setTextSize(15);
        tv.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(tv);
        TextView sv = new TextView(context);
        sv.setText(url);
        sv.setTextColor(Theme.sub(context));
        sv.setTextSize(12);
        sv.setSingleLine(true);
        sv.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams svlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        svlp.topMargin = Ui.dp(context, 2);
        texts.addView(sv, svlp);
        row.addView(texts, tlp);

        TextView edit = chip("编辑", Theme.accent(context), Theme.accentLight(context));
        edit.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                editLink(index);
            }
        });
        row.addView(edit);

        TextView del = chip("删除", Theme.red(context), Theme.redBg(context));
        del.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmDelete(index, name);
            }
        });
        LayoutParams dlp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.leftMargin = Ui.dp(context, 7);
        row.addView(del, dlp);

        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                editLink(index);
            }
        });
        Ui.pressFeedback(row);
        return row;
    }

    private TextView chip(String text, int color, int bg) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(12);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Ui.dp(context, 9), Ui.dp(context, 5), Ui.dp(context, 9), Ui.dp(context, 5));
        tv.setBackground(Ui.rounded(context, bg, 9, 0, 0));
        return tv;
    }

    private void confirmDelete(final int index, String name) {
        Ui.confirm(context, "删除快捷网址",
                "确定删除「" + name + "」吗？内置站点可通过「默认网址」恢复，自定义上传的图标删除后不可恢复。",
                "删除", new Runnable() {
                    @Override
                    public void run() {
                        JSONArray cur = host.read();
                        JSONArray next = new JSONArray();
                        for (int j = 0; j < cur.length(); j++) {
                            if (j != index) next.put(cur.opt(j));
                        }
                        host.write(next);
                        render();
                        Actions.toast(context, "已删除「" + name + "」");
                    }
                });
    }

    private void editLink(final int index) {
        JSONArray arr = host.read();
        JSONObject existing = index >= 0 ? arr.optJSONObject(index) : null;
        LinkEditDialog.show(context, index, existing, Math.min(arr.length(), Config.MAX_QUICK_LINKS),
                new LinkEditDialog.IconPicker() {
                    @Override
                    public void pickIcon() {
                        host.pickIcon();
                    }
                }, new LinkEditDialog.OnSave() {
                    @Override
                    public void onSave(int idx, JSONObject item) {
                        JSONArray cur = host.read();
                        JSONArray next = new JSONArray();
                        if (idx >= 0) {
                            for (int j = 0; j < cur.length(); j++) next.put(j == idx ? item : cur.opt(j));
                        } else {
                            for (int j = 0; j < cur.length(); j++) next.put(cur.opt(j));
                            next.put(item);
                        }
                        host.write(next);
                        render();
                    }
                });
    }

    private View actions() {
        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(HORIZONTAL);

        TextView add = Ui.actionButton(context, "添加网址", true);
        add.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                editLink(-1);
            }
        });
        actions.addView(add, new LayoutParams(0, Ui.dp(context, 44), 1f));

        TextView reset = Ui.actionButton(context, "默认网址", false);
        reset.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.confirm(context, "恢复默认网址",
                        "将用内置的 8 个官方图标站点替换当前列表，自定义添加的网址会被覆盖。",
                        "恢复", new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    host.write(new JSONArray(Config.DEFAULT_QUICK_LINKS));
                                } catch (Throwable ignored) {
                                }
                                render();
                                Actions.toast(context, "已恢复默认快捷网址");
                            }
                        });
            }
        });
        LayoutParams rlp = new LayoutParams(0, Ui.dp(context, 44), 1f);
        rlp.leftMargin = Ui.dp(context, 10);
        actions.addView(reset, rlp);
        return actions;
    }

    private LayoutParams actionsParams() {
        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(context, 12);
        lp.bottomMargin = Ui.dp(context, 4);
        return lp;
    }
}