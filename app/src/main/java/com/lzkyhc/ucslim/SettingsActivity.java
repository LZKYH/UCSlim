package com.lzkyhc.ucslim;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Iterator;
import java.util.Map;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 模块独立设置页（LSPosed 场景）。
 * 与进程内 SettingsDialog、极简 MinePageView 共用 FeatureRows / QuickLinksCard / SearchCard，
 * 保证三处文案、图标与交互完全一致。
 */
public class SettingsActivity extends AppCompatActivity {
    private static final int REQ_PICK_ICON = 2001;

    private SharedPreferences prefs;
    private JSONObject effective = new JSONObject();
    private boolean dirty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE);
        initEffective();
        Window w = getWindow();
        w.setStatusBarColor(Theme.bg(this));
        w.setNavigationBarColor(Theme.bg(this));
        WindowCompat.getInsetsController(w, w.getDecorView())
                .setAppearanceLightStatusBars(!Theme.isDark(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg(this));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 16);
        content.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 28));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        buildHero(content);
        buildCoreCard(content);
        buildSearchCard(content);
        buildLinksCard(content);
        buildAboutCard(content);

        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, bars.top, 0, bars.bottom);
            return insets;
        });
    }

    /** 若从 UC 设置页跳转而来，会携带当前生效配置；将其合并回模块配置并作为界面初值。 */
    private void initEffective() {
        String extra = getIntent() == null ? null : getIntent().getStringExtra(Config.EXTRA_EFFECTIVE);
        if (extra != null) {
            try {
                JSONObject incoming = new JSONObject(extra);
                for (Iterator<String> it = incoming.keys(); it.hasNext(); ) {
                    if (!Config.isValidKey(it.next())) it.remove();
                }
                effective = new JSONObject(NativeCore.merge(prefsAllJson(), incoming.toString()));
                SharedPreferences.Editor ed = prefs.edit();
                for (Iterator<String> it = effective.keys(); it.hasNext(); ) {
                    String k = it.next();
                    Object v = effective.opt(k);
                    if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
                    else if (v != null) ed.putString(k, String.valueOf(v));
                }
                cleanUnknownPrefs(ed);
                ed.apply();
                notifyConfigChanged();
                return;
            } catch (Throwable ignored) {
            }
        }
        try {
            for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
                if (!Config.isValidKey(e.getKey())) continue;
                Object v = e.getValue();
                if (v instanceof Boolean || v instanceof String || v instanceof Number) {
                    effective.put(e.getKey(), v);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void cleanUnknownPrefs(SharedPreferences.Editor ed) {
        for (String k : prefs.getAll().keySet()) {
            if (!Config.isValidKey(k)) ed.remove(k);
        }
    }

    private String prefsAllJson() {
        JSONObject o = new JSONObject();
        try {
            for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
                if (Config.isValidKey(e.getKey())) o.put(e.getKey(), e.getValue());
            }
        } catch (Throwable ignored) {
        }
        return o.toString();
    }

    /** 写入单个配置并立即同步给浏览器。 */
    private void put(String key, Object value) {
        try {
            effective.put(key, value);
        } catch (Throwable ignored) {
        }
        SharedPreferences.Editor ed = prefs.edit();
        if (value instanceof Boolean) ed.putBoolean(key, (Boolean) value);
        else ed.putString(key, String.valueOf(value));
        ed.apply();
        dirty = true;
        notifyConfigChanged();
    }

    private void buildHero(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.gradient(0xFFFF8E36, 0xFFFF5F00, 24, this));
        card.setElevation(Ui.dp(this, 3));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 16));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout logoBox = new FrameLayout(this);
        logoBox.setBackground(Ui.roundedStroke(0x33FFFFFF, 16, 0x55FFFFFF, 1, this));
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(Ui.loadLogo(this, 42));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logoBox.addView(logo, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        top.addView(logoBox, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 13);
        TextView title = new TextView(this);
        title.setText("UCSlim");
        title.setTextColor(Color.WHITE);
        title.setTextSize(23);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        texts.addView(title);
        TextView sub = new TextView(this);
        sub.setText("简洁 · 高效 · 专注");
        sub.setTextColor(0xE0FFFFFF);
        sub.setTextSize(12);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 3);
        texts.addView(sub, slp);
        top.addView(texts, tlp);

        TextView badge = new TextView(this);
        badge.setText(NativeCore.isLoaded() ? "Rust 核心" : "兼容模式");
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(11);
        badge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        badge.setBackground(Ui.rounded(0x2EFFFFFF, 10, this));
        badge.setPadding(Ui.dp(this, 9), Ui.dp(this, 5), Ui.dp(this, 9), Ui.dp(this, 5));
        top.addView(badge);
        card.addView(top);

        TextView ver = new TextView(this);
        ver.setText("v" + BuildConfig.VERSION_NAME + "  ·  支持 LSPosed / LSPatch / NPatch  ·  适配 UC 19.x");
        ver.setTextColor(0xEBFFFFFF);
        ver.setTextSize(11);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = Ui.dp(this, 12);
        card.addView(ver, vlp);

        Ui.addCard(parent, card);
    }

    private void buildCoreCard(LinearLayout parent) {
        LinearLayout card = Ui.card(this);
        Ui.cardHeader(card, "功能开关", "修改后立即生效，无需重启浏览器", "实时生效");
        FeatureRows.add(card, this, new FeatureRows.Source() {
            @Override
            public boolean get(String key) {
                return effective.optBoolean(key, true);
            }

            @Override
            public void set(String key, boolean value) {
                put(key, value);
            }
        });
        Ui.addCard(parent, card);
    }

    private void buildSearchCard(LinearLayout parent) {
        SearchCard searchCard = new SearchCard(this, new SearchCard.Host() {
            @Override
            public String engine() {
                return effective.optString(Config.KEY_SEARCH_ENGINE, SearchEngines.DEFAULT);
            }

            @Override
            public void engine(String id) {
                put(Config.KEY_SEARCH_ENGINE, id);
            }

            @Override
            public int themeMode() {
                try {
                    return Integer.parseInt(effective.optString(Config.KEY_THEME_MODE, "0"));
                } catch (Throwable ignored) {
                    return Theme.MODE_FOLLOW;
                }
            }

            @Override
            public void themeMode(int mode) {
                put(Config.KEY_THEME_MODE, String.valueOf(mode));
                recreate();
            }
        });
        Ui.addCard(parent, searchCard);
    }

    private void buildLinksCard(LinearLayout parent) {
        QuickLinksCard linksCard = new QuickLinksCard(this, new QuickLinksCard.Host() {
            @Override
            public JSONArray read() {
                return readLinks();
            }

            @Override
            public void write(JSONArray arr) {
                put(Config.KEY_QUICK_LINKS, arr.toString());
            }

            @Override
            public void pickIcon() {
                pickIconFromGallery();
            }
        });
        Ui.addCard(parent, linksCard);
    }

    private JSONArray readLinks() {
        String raw = effective.optString(Config.KEY_QUICK_LINKS, null);
        if (TextUtils.isEmpty(raw)) raw = prefs.getString(Config.KEY_QUICK_LINKS, null);
        if (!TextUtils.isEmpty(raw)) {
            try {
                return Config.clampLinks(new JSONArray(raw));
            } catch (Throwable ignored) {
            }
        }
        try {
            return Config.clampLinks(new JSONArray(Config.DEFAULT_QUICK_LINKS));
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    private void pickIconFromGallery() {
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(intent, "选择图标"), REQ_PICK_ICON);
        } catch (Throwable t) {
            Toast.makeText(this, "无法打开相册", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_ICON || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Bitmap bmp = LinkEditDialog.loadSquareBitmap(this, data.getData(), 144);
        if (bmp == null) {
            Toast.makeText(this, "图片读取失败", Toast.LENGTH_SHORT).show();
            return;
        }
        LinkEditDialog.deliverPickedBitmap(bmp);
    }

    private void buildAboutCard(LinearLayout parent) {
        LinearLayout card = Ui.card(this);
        Ui.cardHeader(card, "关于 UCSlim", null, "v" + BuildConfig.VERSION_NAME);
        TextView desc = new TextView(this);
        desc.setText("UCSlim 采用 Rust 原生核心 + 精简注入层，通过 LSPosed / LSPatch / NPatch 作用于 UC 浏览器，"
                + "提供去广告、隐藏短剧入口、官方图标简洁主页与极简「我的」页。\n\n"
                + "· 已适配 UC 浏览器 19.3.8.1574 及后续 19.x 版本\n"
                + "· 快捷网址自动采用 App Store 官方圆角矩形图标，可上传自定义图标，长按可编辑/置顶/删除\n"
                + "· 点击主页搜索框直达 UC 原生搜索界面，搜索记录、热搜榜与引擎均由 UC 原生维护\n"
                + "· 搜索引擎列表自动合并 UC 原生引擎，外观默认跟随浏览器浅色/深色模式\n"
                + "· 修改设置后立即同步生效，返回浏览器即可查看\n"
                + "· 若使用 LSPatch / NPatch，将模块嵌入 UC 并勾选作用域即可");
        desc.setTextColor(Theme.sub(this));
        desc.setTextSize(12.5f);
        desc.setLineSpacing(Ui.dp(this, 3), 1f);
        card.addView(desc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView reset = Ui.actionButton(this, "恢复全部默认设置", false);
        reset.setOnClickListener(v -> Ui.confirm(this, "恢复默认设置",
                "确定将所有功能开关、搜索设置与快捷网址恢复为默认状态吗？", "恢复默认",
                new Runnable() {
                    @Override
                    public void run() {
                        resetAllDefaults();
                    }
                }));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 44));
        rlp.topMargin = Ui.dp(this, 14);
        card.addView(reset, rlp);
        Ui.addCard(parent, card);
    }

    private void resetAllDefaults() {
        prefs.edit().clear().apply();
        try {
            effective = new JSONObject(Config.defaultsJson());
        } catch (Throwable t) {
            effective = new JSONObject();
        }
        // 将默认值持久化，保证重启后与 finish() 下发的都是完整默认配置
        SharedPreferences.Editor ed = prefs.edit();
        for (Iterator<String> it = effective.keys(); it.hasNext(); ) {
            String k = it.next();
            Object v = effective.opt(k);
            if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            else if (v != null) ed.putString(k, String.valueOf(v));
        }
        ed.apply();
        // recreate() 会复用原 Intent：从 UC 跳转而来时其中携带旧配置 EXTRA_EFFECTIVE，
        // 若不移除，initEffective() 会把旧值合并回 prefs，导致恢复默认被覆盖失效。
        if (getIntent() != null) getIntent().removeExtra(Config.EXTRA_EFFECTIVE);
        dirty = true;
        notifyConfigChanged();
        recreate();
        Toast.makeText(this, "已恢复默认设置", Toast.LENGTH_SHORT).show();
    }

    private void notifyConfigChanged() {
        try {
            getContentResolver().notifyChange(Config.URI, null);
        } catch (Throwable ignored) {
        }
        try {
            Intent b = new Intent(Config.ACTION_UPDATED);
            b.setPackage("com.UCMobile");
            b.putExtra(Config.EXTRA_EFFECTIVE, effective.toString());
            sendBroadcast(b);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void finish() {
        try {
            if (getCallingActivity() != null) {
                Intent data = new Intent();
                data.putExtra(Config.EXTRA_EFFECTIVE, effective.toString());
                setResult(RESULT_OK, data);
            } else if (dirty) {
                deliverToUc();
            }
        } catch (Throwable ignored) {
        }
        super.finish();
    }

    private void deliverToUc() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage("com.UCMobile");
            if (launch == null) return;
            launch.putExtra("ucslim_effective", effective.toString());
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(launch);
        } catch (Throwable ignored) {
        }
    }
}