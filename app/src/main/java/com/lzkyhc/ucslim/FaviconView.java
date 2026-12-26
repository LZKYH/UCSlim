package com.lzkyhc.ucslim;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * App Store 风格圆角矩形图标视图：
 * 自定义上传图标 > 内置/在线官方图标 > 首字图标兜底，任何情况下都有清晰图标显示。
 */
public class FaviconView extends FrameLayout {
    private static final int[] LETTER_COLORS = {
            0xFFFF6A00, 0xFF2D6CFF, 0xFFFB7299, 0xFF00A862,
            0xFF7B61FF, 0xFFE1251B, 0xFF00897B, 0xFF5C6BC0
    };

    private final ImageView image;
    private final TextView letter;
    private String currentUrl;
    private int sizePx;
    private Bitmap lastSource;
    private Drawable lastDrawable;

    public FaviconView(Context context, int sizeDp) {
        super(context);
        sizePx = Ui.dp(context, sizeDp);
        setLayoutParams(new FrameLayout.LayoutParams(sizePx, sizePx));
        setBackground(Ui.rounded(context, Theme.chip(context), 12, 0x00000000, 0));

        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.FIT_XY);
        addView(image, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        letter = new TextView(context);
        letter.setGravity(Gravity.CENTER);
        letter.setTextColor(Color.WHITE);
        letter.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        letter.setTextSize(Math.max(12f, sizeDp * 0.42f));
        addView(letter, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    /** 完整绑定：自定义图标（Base64）> 内置官方图标 > 在线官方图标 > 首字图标。 */
    public void bind(String name, String url, String iconKey, String iconData) {
        currentUrl = url;
        showLetter(name);
        if (!TextUtils.isEmpty(iconData)) {
            Bitmap custom = FaviconLoader.customBitmap(iconData);
            if (custom != null) {
                showBitmap(custom);
                return;
            }
        }
        if (!TextUtils.isEmpty(iconKey)) {
            Bitmap bmp = FaviconLoader.getKnownBitmap(getContext(), iconKey);
            if (bmp != null) {
                showBitmap(bmp);
                return;
            }
        }
        bindOfficial(name, url);
    }

    /** 兼容旧调用：内置官方图标 > 在线官方图标 > 首字图标。 */
    public void bind(String name, String url, String iconKey) {
        bind(name, url, iconKey, null);
    }

    private void bindOfficial(final String name, final String url) {
        String host = FaviconLoader.hostOf(url);
        String key = FaviconLoader.knownKey(host);
        if (key != null) {
            Bitmap bmp = FaviconLoader.getKnownBitmap(getContext(), key);
            if (bmp != null) {
                showBitmap(bmp);
                return;
            }
        }
        if (host.length() > 0) {
            Bitmap cached = FaviconLoader.getDiskBitmap(getContext(), host);
            if (cached != null) {
                showBitmap(cached);
                return;
            }
            FaviconLoader.fetch(getContext(), host, name, new FaviconLoader.Callback() {
                @Override
                public void onLoaded(Bitmap bitmap) {
                    if (url != null && url.equals(currentUrl)) showBitmap(bitmap);
                }
            });
        }
    }

    private void showBitmap(Bitmap bmp) {
        if (bmp == null) return;
        // 同一图标重复绑定时复用已裁剪的圆角 Drawable，避免列表重建时反复分配 Bitmap
        Drawable d = lastDrawable;
        if (bmp != lastSource || d == null) {
            BitmapDrawable rounded = Ui.roundedIcon(getContext(), bmp, sizePx, 0.22f);
            d = rounded != null ? rounded : new BitmapDrawable(getContext().getResources(), bmp);
            lastSource = bmp;
            lastDrawable = d;
        }
        image.setImageDrawable(d);
        image.setVisibility(VISIBLE);
        letter.setVisibility(GONE);
    }

    /** 首字图标：圆角矩形品牌色底 + 白色首字。 */
    private void showLetter(String name) {
        String label = firstChar(name);
        letter.setText(label);
        int color = LETTER_COLORS[Math.floorMod((name == null ? "" : name).hashCode(), LETTER_COLORS.length)];
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(sizePx * 0.22f);
        letter.setBackground(bg);
        image.setVisibility(GONE);
        letter.setVisibility(VISIBLE);
    }

    private static String firstChar(String name) {
        if (TextUtils.isEmpty(name)) return "?";
        String s = name.trim();
        if (s.isEmpty()) return "?";
        char c = s.charAt(0);
        if (Character.isLetterOrDigit(c)) {
            return String.valueOf(Character.toUpperCase(c));
        }
        return s.substring(0, Math.min(1, s.length()));
    }
}
