package com.lzkyhc.ucslim;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;

/** 公共 UI 工具：主题色、尺寸、圆角背景、统一卡片/开关行组件与圆角 Logo 裁剪。 */
public final class Ui {
    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable rounded(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable d = rounded(color, radiusDp, c);
        if (strokeDp > 0) d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable roundedStroke(int color, float radiusDp, int strokeColor, float strokeDp, Context c) {
        return rounded(c, color, radiusDp, strokeColor, strokeDp);
    }

    public static GradientDrawable gradient(int start, int end, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static int statusBarHeight(Context c) {
        int res = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return res > 0 ? c.getResources().getDimensionPixelSize(res) : dp(c, 28);
    }

    /** 主题无关的按压透明度反馈，不消费触摸事件（不影响原有 OnClickListener）。 */
    public static void pressFeedback(View v) {
        v.setClickable(true);
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        view.animate().alpha(0.84f).setDuration(80).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        view.animate().alpha(1f).setDuration(120).start();
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    /** 标准白底圆角卡片容器。 */
    public static LinearLayout card(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedStroke(Theme.card(c), 22, Theme.line(c), 1, c));
        card.setElevation(dp(c, 2));
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 10));
        return card;
    }

    public static void addCard(LinearLayout parent, LinearLayout card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(parent.getContext(), 14);
        parent.addView(card, lp);
    }

    /** 统一卡片标题区：橙色竖条 + 标题 + 右侧徽章/提示 + 可选副标题。 */
    public static void cardHeader(LinearLayout card, String title, String subtitle, String badgeText) {
        Context c = card.getContext();
        LinearLayout header = new LinearLayout(c);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View accent = new View(c);
        accent.setBackground(rounded(Theme.accent(c), 2, c));
        header.addView(accent, new LinearLayout.LayoutParams(dp(c, 4), dp(c, 16)));
        TextView tv = new TextView(c);
        tv.setText(title);
        tv.setTextColor(Theme.text(c));
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = dp(c, 8);
        header.addView(tv, tlp);
        if (!TextUtils.isEmpty(badgeText)) {
            TextView badge = new TextView(c);
            badge.setText(badgeText);
            badge.setTextColor(Theme.accent(c));
            badge.setTextSize(10.5f);
            badge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            badge.setBackground(rounded(Theme.accentLight(c), 8, c));
            badge.setPadding(dp(c, 7), dp(c, 3), dp(c, 7), dp(c, 3));
            header.addView(badge);
        }
        card.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (!TextUtils.isEmpty(subtitle)) {
            TextView sv = new TextView(c);
            sv.setText(subtitle);
            sv.setTextColor(Theme.sub(c));
            sv.setTextSize(11.5f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.leftMargin = dp(c, 12);
            slp.topMargin = dp(c, 3);
            slp.bottomMargin = dp(c, 4);
            card.addView(sv, slp);
        } else {
            View gap = new View(c);
            card.addView(gap, new LinearLayout.LayoutParams(1, dp(c, 6)));
        }
    }

    public static View divider(Context c, int leftMarginDp) {
        View line = new View(c);
        line.setBackgroundColor(Theme.line(c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 0.6f));
        lp.leftMargin = dp(c, leftMarginDp);
        line.setLayoutParams(lp);
        return line;
    }

    /** 统一的浅色确认弹窗（不依赖宿主主题），确认后才执行动作。 */
    public static void confirm(Context c, String title, String message, String positive, final Runnable onConfirm) {
        try {
            new AlertDialog.Builder(new ContextThemeWrapper(c, Theme.dialogTheme(c)))
                    .setTitle(title)
                    .setMessage(message)
                    .setNegativeButton("取消", null)
                    .setPositiveButton(positive, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            if (onConfirm != null) onConfirm.run();
                        }
                    })
                    .show();
        } catch (Throwable ignored) {
        }
    }

    /** 统一的浅色单选弹窗，用于搜索引擎等互斥选项。 */
    public static void singleChoice(Context c, String title, String[] items, int checked,
                                    final DialogInterface.OnClickListener onPick) {
        try {
            new AlertDialog.Builder(new ContextThemeWrapper(c, Theme.dialogTheme(c)))
                    .setTitle(title)
                    .setSingleChoiceItems(items, checked, onPick)
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Throwable ignored) {
        }
    }

    /** 统一的列表式操作菜单（长按快捷网址等场景）。 */
    public static void menu(Context c, String title, String[] items, final DialogInterface.OnClickListener onPick) {
        try {
            new AlertDialog.Builder(new ContextThemeWrapper(c, Theme.dialogTheme(c)))
                    .setTitle(title)
                    .setItems(items, onPick)
                    .setNegativeButton("取消", null)
                    .show();
        } catch (Throwable ignored) {
        }
    }

    /** 圆角彩色图标底座（34~42dp 常用尺寸）。 */
    public static FrameLayout iconTile(Context c, int iconType, int iconColor, int iconBg, int tileDp, int iconDp, float radiusDp) {
        FrameLayout tile = new FrameLayout(c);
        tile.setBackground(rounded(iconBg, radiusDp, c));
        IconView icon = new IconView(c, iconType, iconColor);
        int is = dp(c, iconDp);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(is, is);
        ilp.gravity = Gravity.CENTER;
        tile.addView(icon, ilp);
        tile.setLayoutParams(new LinearLayout.LayoutParams(dp(c, tileDp), dp(c, tileDp)));
        return tile;
    }

    /** 统一图标开关行：左侧彩色图标 + 标题/说明 + ToggleView（行点击切换开关）。 */
    public static LinearLayout switchRow(Context c, String title, String subtitle, boolean checked,
                                         int iconType, int iconColor, int iconBg,
                                         final ToggleView.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 10), 0, dp(c, 10));

        row.addView(iconTile(c, iconType, iconColor, iconBg, 34, 18, 10));

        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = dp(c, 11);
        tlp.rightMargin = dp(c, 8);
        TextView tv = new TextView(c);
        tv.setText(title);
        tv.setTextColor(Theme.text(c));
        tv.setTextSize(14.5f);
        tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texts.addView(tv);
        if (!TextUtils.isEmpty(subtitle)) {
            TextView sv = new TextView(c);
            sv.setText(subtitle);
            sv.setTextColor(Theme.sub(c));
            sv.setTextSize(11);
            sv.setLineSpacing(0, 1.08f);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(c, 2);
            texts.addView(sv, slp);
        }
        row.addView(texts, tlp);

        final ToggleView toggle = new ToggleView(c);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setTag(toggle);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle.performClick();
            }
        });
        pressFeedback(row);
        return row;
    }

    /** 统一圆角按钮（primary=true 橙色渐变实心，否则浅橙底橙字）。 */
    public static TextView actionButton(Context c, String text, boolean primary) {
        TextView btn = new TextView(c);
        btn.setText(text);
        btn.setTextSize(14);
        btn.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(primary
                ? gradient(Theme.accentStart(c), Theme.accentEnd(c), 13, c)
                : rounded(Theme.accentLight(c), 13, c));
        btn.setTextColor(primary ? Theme.whiteOrDarkText(c) : Theme.accent(c));
        btn.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        pressFeedback(btn);
        return btn;
    }

    /** 圆角矩形图标：中心裁剪缩放 + 圆角蒙版（App Store 图标风格）。 */
    public static BitmapDrawable roundedIcon(Context context, Bitmap src, int sizePx, float radiusRatio) {
        if (src == null || sizePx <= 0) return null;
        Bitmap scaled = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas scaleCanvas = new Canvas(scaled);
        float scale = Math.min((float) sizePx / src.getWidth(), (float) sizePx / src.getHeight());
        int dw = Math.max(1, Math.round(src.getWidth() * scale));
        int dh = Math.max(1, Math.round(src.getHeight() * scale));
        Bitmap resized = Bitmap.createScaledBitmap(src, dw, dh, true);
        scaleCanvas.drawBitmap(resized, (sizePx - dw) / 2f, (sizePx - dh) / 2f, null);
        if (resized != src) resized.recycle();

        Bitmap out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        float r = sizePx * radiusRatio;
        canvas.drawRoundRect(new RectF(0, 0, sizePx, sizePx), r, r, paint);
        scaled.recycle();
        return new BitmapDrawable(context.getResources(), out);
    }

    /** 加载松鼠 Logo 并裁剪圆角矩形，兼容 LSPosed 与 LSPatch/NPatch 资源合并。 */
    public static Drawable loadLogo(Context context, int sizeDp) {
        int px = Math.max(48, dp(context, sizeDp));
        try (InputStream is = Ui.class.getClassLoader().getResourceAsStream("assets/ic_ucslim_logo.png")) {
            if (is != null) {
                BitmapDrawable d = roundedIcon(context, BitmapFactory.decodeStream(is), px, 0.22f);
                if (d != null) return d;
            }
        } catch (Throwable ignored) {
        }
        for (String path : new String[]{"ic_ucslim_logo.png", "assets/ic_ucslim_logo.png"}) {
            try (InputStream is = context.getAssets().open(path)) {
                BitmapDrawable d = roundedIcon(context, BitmapFactory.decodeStream(is), px, 0.22f);
                if (d != null) return d;
            } catch (Throwable ignored) {
            }
        }
        try {
            Context module = context.createPackageContext("com.lzkyhc.ucslim", Context.CONTEXT_IGNORE_SECURITY);
            int id = module.getResources().getIdentifier("ic_ucslim_logo", "drawable", "com.lzkyhc.ucslim");
            if (id != 0) {
                Drawable d = module.getDrawable(id);
                if (d instanceof BitmapDrawable) {
                    BitmapDrawable rd = roundedIcon(context, ((BitmapDrawable) d).getBitmap(), px, 0.22f);
                    if (rd != null) return rd;
                } else if (d != null) {
                    return d;
                }
            }
        } catch (Throwable ignored) {
        }
        return fallbackLogo(context, px);
    }

    private static Drawable fallbackLogo(Context context, int px) {
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, px, px, 0xFFFF8A2A, 0xFFFF5A00, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, px, px), px * 0.22f, px * 0.22f, bg);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(Color.WHITE);
        tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(px * 0.38f);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float baseline = px / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText("UCS", px / 2f, baseline, tp);
        return new BitmapDrawable(context.getResources(), bmp);
    }
}
