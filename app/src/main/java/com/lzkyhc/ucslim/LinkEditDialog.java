package com.lzkyhc.ucslim;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * 快捷网址编辑弹窗（独立 SettingsActivity 与进程内 SettingsDialog 共用）。
 * - 输入校验或数量超限未通过时不自动关闭弹窗；
 * - 编辑网址时预览图标实时联动，换域名不再残留旧站 iconKey；
 * - 选图返回后按当前输入框内容刷新预览；
 * - 统一的浅色 Material 弹窗与圆角输入框样式。
 */
final class LinkEditDialog {
    /** 浏览器进程内选择自定义图标的请求码（由 XposedEntry 转发结果）。 */
    static final int REQ_PICK_ICON = 2002;

    private static LinkEditDialog sActive;
    private static long sLastResultAt;
    private static String sLastResultUri = "";

    interface IconPicker {
        void pickIcon();
    }

    interface OnSave {
        void onSave(int index, JSONObject item);
    }

    private final Context context;
    private final AlertDialog dialog;
    private final int index;
    private final int currentCount;
    private final JSONObject existing;
    private final String baseIcon;
    private final String baseColor;
    private final String existingIconData;
    private final String existingUrl;
    private final OnSave onSave;
    private final IconPicker iconPicker;

    private final FaviconView preview;
    private final EditText nameEt;
    private final EditText urlEt;
    private final Handler main = new Handler(Looper.getMainLooper());

    private Bitmap pickedIcon;
    private String pickedIconData;
    private boolean iconCleared;
    private final Runnable previewTask = new Runnable() {
        @Override
        public void run() {
            refreshPreview();
        }
    };

    private LinkEditDialog(Context context, final JSONObject existing, final int currentCount, final int index,
                           IconPicker picker, OnSave onSave) {
        this.context = context;
        this.currentCount = currentCount;
        this.index = index;
        this.existing = existing;
        this.existingIconData = existing != null ? existing.optString("iconData", "") : "";
        this.existingUrl = existing != null ? existing.optString("url", "") : "";
        this.baseIcon = existing != null ? existing.optString("icon", "") : "";
        this.baseColor = existing != null ? existing.optString("color", "") : "";
        this.onSave = onSave;
        this.iconPicker = picker;

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(context, 20);
        box.setPadding(pad, Ui.dp(context, 10), pad, Ui.dp(context, 4));

        LinearLayout iconRow = new LinearLayout(context);
        iconRow.setOrientation(LinearLayout.HORIZONTAL);
        iconRow.setGravity(Gravity.CENTER_VERTICAL);
        iconRow.setBackground(Ui.rounded(context, Theme.chip(context), 14, 0, 0));
        iconRow.setPadding(Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 12));

        preview = new FaviconView(context, 52);
        iconRow.addView(preview, new LinearLayout.LayoutParams(Ui.dp(context, 52), Ui.dp(context, 52)));

        LinearLayout right = new LinearLayout(context);
        right.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rlp.leftMargin = Ui.dp(context, 14);
        TextView title = new TextView(context);
        title.setText("图标预览");
        title.setTextColor(Theme.text(context));
        title.setTextSize(13);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        right.addView(title);
        TextView sub = new TextView(context);
        sub.setText("自定义 > 官方图标 > 首字");
        sub.setTextColor(Theme.sub(context));
        sub.setTextSize(11);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(context, 2);
        slp.bottomMargin = Ui.dp(context, 8);
        right.addView(sub, slp);

        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView pickBtn = Ui.actionButton(context, "上传图标", true);
        pickBtn.setTextSize(12);
        pickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (LinkEditDialog.this.iconPicker != null) LinkEditDialog.this.iconPicker.pickIcon();
            }
        });
        btnRow.addView(pickBtn, new LinearLayout.LayoutParams(0, Ui.dp(context, 34), 1f));
        TextView autoBtn = Ui.actionButton(context, "自动图标", false);
        autoBtn.setTextSize(12);
        autoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickedIcon = null;
                pickedIconData = null;
                iconCleared = true;
                refreshPreview();
            }
        });
        LinearLayout.LayoutParams ablp = new LinearLayout.LayoutParams(0, Ui.dp(context, 34), 1f);
        ablp.leftMargin = Ui.dp(context, 8);
        btnRow.addView(autoBtn, ablp);
        right.addView(btnRow);
        iconRow.addView(right, rlp);
        box.addView(iconRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        nameEt = makeInput(context, "名称（例如 百度）", InputType.TYPE_CLASS_TEXT, 16);
        if (existing != null) nameEt.setText(existing.optString("name", ""));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 44));
        nlp.topMargin = Ui.dp(context, 12);
        box.addView(nameEt, nlp);

        urlEt = makeInput(context, "网址（例如 https://m.baidu.com）", InputType.TYPE_TEXT_VARIATION_URI, 300);
        if (existing != null) urlEt.setText(existing.optString("url", ""));
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 44));
        ulp.topMargin = Ui.dp(context, 10);
        box.addView(urlEt, ulp);

        TextView tip = new TextView(context);
        tip.setText("不上传图标时自动读取官方圆角图标，读取不到则显示首字图标");
        tip.setTextColor(Theme.sub(context));
        tip.setTextSize(11);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(context, 8);
        box.addView(tip, tlp);

        refreshPreview();

        android.view.ContextThemeWrapper themed =
                new android.view.ContextThemeWrapper(context, Theme.dialogTheme(context));
        dialog = new AlertDialog.Builder(themed)
                .setTitle(index >= 0 ? "编辑快捷网址" : "添加网址")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                main.removeCallbacks(previewTask);
                if (sActive == LinkEditDialog.this) sActive = null;
            }
        });

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void afterTextChanged(Editable s) { schedulePreview(); }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
        };
        nameEt.addTextChangedListener(watcher);
        urlEt.addTextChangedListener(watcher);
    }

    private static EditText makeInput(Context c, String hint, int inputType, int maxLen) {
        EditText et = new EditText(c);
        et.setHint(hint);
        et.setHintTextColor(Theme.sub(c));
        et.setTextColor(Theme.text(c));
        et.setTextSize(14);
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLen)});
        et.setGravity(Gravity.CENTER_VERTICAL);
        et.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 12), 0);
        et.setBackground(Ui.roundedStroke(Theme.input(c), 12, Theme.chipBorder(c), 1, c));
        return et;
    }

    static void show(Context context, int index, final JSONObject existing, int currentCount,
                     IconPicker picker, final OnSave onSave) {
        try {
            // 同一时刻只保留一个编辑弹窗，避免旧弹窗泄漏与选图结果串台
            if (sActive != null) {
                try {
                    sActive.dialog.dismiss();
                } catch (Throwable ignored) {
                }
                sActive = null;
            }
            final LinkEditDialog d = new LinkEditDialog(context, existing, currentCount, index, picker, onSave);
            sActive = d;
            d.dialog.setOnShowListener(new DialogInterface.OnShowListener() {
                @Override
                public void onShow(DialogInterface dialog) {
                    d.dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
                    d.dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Theme.accent(context));
                    d.dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Theme.sub(context));
                    d.dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            d.save();
                        }
                    });
                }
            });
            d.dialog.show();
        } catch (Throwable t) {
            Actions.toast(context, "打开编辑窗口失败");
        }
    }

    static void deliverPickedBitmap(Bitmap bmp) {
        if (bmp != null && sActive != null) {
            sActive.pickedIcon = bmp;
            sActive.pickedIconData = encodeIcon(bmp);
            sActive.iconCleared = false;
            sActive.refreshPreview();
        }
    }

    /**
     * 接收浏览器进程内的选图结果。
     * Instrumentation 与具体 Activity 两条 Hook 可能重复投递，按 URI + 时间窗去重。
     */
    static void handleActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_PICK_ICON) return;
        String uriStr = data != null && data.getData() != null ? data.getData().toString() : "";
        long now = System.currentTimeMillis();
        if (now - sLastResultAt < 800 && uriStr.equals(sLastResultUri)) return;
        sLastResultAt = now;
        sLastResultUri = uriStr;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        if (sActive == null) return;
        Bitmap bmp = loadSquareBitmap(sActive.context, data.getData(), 144);
        if (bmp == null) {
            Actions.toast(sActive.context, "图片读取失败");
            return;
        }
        deliverPickedBitmap(bmp);
    }

    private void schedulePreview() {
        main.removeCallbacks(previewTask);
        main.postDelayed(previewTask, 300);
    }

    private void refreshPreview() {
        String n = nameEt.getText().toString().trim();
        String u = urlEt.getText().toString().trim();
        if (pickedIcon != null) {
            preview.bind(n, u, "", pickedIconData != null ? pickedIconData : encodeIcon(pickedIcon));
            return;
        }
        boolean sameHost = !TextUtils.isEmpty(existingUrl)
                && FaviconLoader.hostOf(existingUrl).equals(FaviconLoader.hostOf(u));
        String iconKey = (!iconCleared && sameHost) ? baseIcon : "";
        String iconData = (!iconCleared && sameHost) ? existingIconData : "";
        preview.bind(n, u, iconKey, iconData);
    }

    private void save() {
        String name = nameEt.getText().toString().trim();
        String url = urlEt.getText().toString().trim();
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(url)) {
            Actions.toast(context, "名称和网址不能为空");
            return;
        }
        if (index < 0 && currentCount >= Config.MAX_QUICK_LINKS) {
            Actions.toast(context, "最多 " + Config.MAX_QUICK_LINKS + " 个快捷网址");
            return;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        if (TextUtils.isEmpty(FaviconLoader.hostOf(url))) {
            Actions.toast(context, "请输入有效的网址");
            return;
        }
        try {
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("url", url);
            boolean sameHost = FaviconLoader.hostOf(existingUrl).equals(FaviconLoader.hostOf(url));
            if (existing != null && sameHost) {
                if (!TextUtils.isEmpty(baseIcon)) obj.put("icon", baseIcon);
                if (!TextUtils.isEmpty(baseColor)) obj.put("color", baseColor);
            }
            if (pickedIcon != null) {
                String data = pickedIconData != null ? pickedIconData : encodeIcon(pickedIcon);
                if (!TextUtils.isEmpty(data)) obj.put("iconData", data);
            } else if (!iconCleared && !TextUtils.isEmpty(existingIconData)) {
                // 用户自定义上传的图标即使用户改了网址也保留（自定义优先于官方图标）
                obj.put("iconData", existingIconData);
            }
            main.removeCallbacks(previewTask);
            onSave.onSave(index, obj);
            dialog.dismiss();
        } catch (Throwable t) {
            Actions.toast(context, "保存失败");
        }
    }

    static Bitmap loadSquareBitmap(Context context, Uri uri, int size) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(is, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            int max = Math.max(bounds.outWidth, bounds.outHeight);
            while (max / sample > size * 2) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap src;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                src = BitmapFactory.decodeStream(is, null, opts);
            }
            if (src == null) return null;
            int side = Math.min(src.getWidth(), src.getHeight());
            Bitmap square = Bitmap.createBitmap(src, (src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);
            if (square != src) src.recycle();
            Bitmap scaled = Bitmap.createScaledBitmap(square, size, size, true);
            if (scaled != square) square.recycle();
            return scaled;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String encodeIcon(Bitmap bmp) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 92, bos);
            return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }
}
