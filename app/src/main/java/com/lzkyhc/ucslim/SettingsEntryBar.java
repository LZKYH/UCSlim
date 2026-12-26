package com.lzkyhc.ucslim;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 注入到原版「我的」页底部的 UCSlim 设置板块。 */
public class SettingsEntryBar extends LinearLayout {
    public SettingsEntryBar(Context context) {
        super(context);
        setOrientation(LinearLayout.HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setBackground(Ui.roundedStroke(Theme.card(context), 16, Theme.line(context), 1, context));
        setElevation(Ui.dp(context, 6));
        setPadding(Ui.dp(context, 14), Ui.dp(context, 10), Ui.dp(context, 12), Ui.dp(context, 10));
        setClickable(true);

        ImageView logo = new ImageView(context);
        logo.setImageDrawable(Ui.loadLogo(context, 36));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(logo, new LinearLayout.LayoutParams(Ui.dp(context, 36), Ui.dp(context, 36)));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 10);
        TextView title = new TextView(context);
        title.setText("UCSlim 精简设置");
        title.setTextColor(Theme.text(context));
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texts.addView(title);
        TextView sub = new TextView(context);
        sub.setText("去广告 · 简洁主页 · 极简我的页");
        sub.setTextColor(Theme.sub(context));
        sub.setTextSize(11);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(context, 2);
        texts.addView(sub, slp);
        addView(texts, tlp);

        FrameLayout arrowWrap = new FrameLayout(context);
        IconView arrow = new IconView(context, IconView.CHEVRON, Theme.accent(context));
        arrowWrap.addView(arrow, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        addView(arrowWrap, new LinearLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20)));

        setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Actions.openSettings(getContext());
            }
        });
    }
}
