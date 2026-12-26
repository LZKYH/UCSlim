package com.lzkyhc.ucslim;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 简洁主页：官方圆角图标快捷网址 + 常用功能 + 可切换分类的精选发现。
 * 点击搜索栏直接进入 UC 原生搜索界面，搜索记录与热搜榜由原生界面维护并同步显示。
 * 主题默认跟随 UC 原生浅色/深色模式。
 */
public class HomePageView extends FrameLayout {
    private final Context context;
    private final LinearLayout content;
    private final Runnable configListener;

    private GridLayout linksGrid;
    private LinearLayout categoryBar;
    private GridLayout feedGrid;
    private View feedHeader;
    private View feedCatScroll;
    private int feedOffset;
    private String feedCategory = "全部";
    private boolean lastDark;

    public HomePageView(Context context) {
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
        content.setPadding(padH, Ui.statusBarHeight(context) + Ui.dp(context, 10), padH, Ui.dp(context, 88));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        feedCategory = Config.getString(Config.KEY_FEED_CATEGORY, "全部");
        lastDark = Theme.isDark(context);
        buildContent();

        configListener = new Runnable() {
            @Override
            public void run() {
                boolean dark = Theme.isDark(context);
                if (dark != lastDark) {
                    lastDark = dark;
                    rebuildAll();
                    return;
                }
                rebuildLinks();
                String cat = Config.getString(Config.KEY_FEED_CATEGORY, "全部");
                if (!cat.equals(feedCategory)) {
                    feedCategory = cat;
                    rebuildCategories();
                    rebuildFeed();
                }
            }
        };
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        Config.addListener(configListener);
        rebuildLinks();
        rebuildFeed();
    }

    @Override
    protected void onDetachedFromWindow() {
        Config.removeListener(configListener);
        super.onDetachedFromWindow();
    }

    private void buildContent() {
        setBackgroundColor(Theme.bg(context));
        buildHeader();
        buildSearch();
        linksGrid = new GridLayout(context);
        buildLinksCard();
        buildQuickFunctions();
        categoryBar = new LinearLayout(context);
        feedGrid = new GridLayout(context);
        buildFeedSection();
    }

    private void rebuildAll() {
        content.removeAllViews();
        buildContent();
    }

    // ------------------------------------------------------------------
    // 顶部与原生搜索入口
    // ------------------------------------------------------------------

    private void buildHeader() {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = Ui.dp(context, 14);
        content.addView(row, rlp);

        ImageView logo = new ImageView(context);
        logo.setImageDrawable(Ui.loadLogo(context, 40));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(logo, new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));

        LinearLayout titleBox = new LinearLayout(context);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 10);
        TextView title = new TextView(context);
        title.setText("UCSlim");
        title.setTextColor(Theme.text(context));
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titleBox.addView(title);
        TextView sub = new TextView(context);
        sub.setText("简洁 · 高效 · 专注");
        sub.setTextColor(Theme.sub(context));
        sub.setTextSize(11);
        titleBox.addView(sub);
        row.addView(titleBox, tlp);

        FrameLayout settingsBtn = new FrameLayout(context);
        settingsBtn.setBackground(Ui.roundedStroke(Theme.card(context), 14, Theme.line(context), 1, context));
        settingsBtn.setElevation(Ui.dp(context, 1.5f));
        IconView gear = new IconView(context, IconView.SLIDERS, Theme.accent(context));
        int gs = Ui.dp(context, 20);
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(gs, gs);
        glp.gravity = Gravity.CENTER;
        settingsBtn.addView(gear, glp);
        settingsBtn.setOnClickListener(v -> Actions.openSettings(context));
        Ui.pressFeedback(settingsBtn);
        row.addView(settingsBtn, new LinearLayout.LayoutParams(Ui.dp(context, 38), Ui.dp(context, 38)));
    }

    private void buildSearch() {
        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Ui.roundedStroke(Theme.card(context), 24, Theme.line(context), 1, context));
        bar.setElevation(Ui.dp(context, 2.5f));
        bar.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 6), 0);
        bar.setClickable(true);
        bar.setOnClickListener(v -> Actions.openNativeSearch(context, null));

        IconView searchIcon = new IconView(context, IconView.SEARCH, Theme.accent(context));
        bar.addView(searchIcon, new LinearLayout.LayoutParams(Ui.dp(context, 18), Ui.dp(context, 18)));

        TextView hint = new TextView(context);
        hint.setText("搜索或输入网址");
        hint.setTextColor(Theme.sub(context));
        hint.setTextSize(14);
        hint.setSingleLine(true);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        hint.setIncludeFontPadding(false);
        hint.setPadding(Ui.dp(context, 9), 0, Ui.dp(context, 4), 0);
        bar.addView(hint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout scanBtn = iconButton(IconView.SCAN, Theme.accent(context), 25, 40);
        scanBtn.setOnClickListener(v -> Actions.openScanner(context));
        Ui.pressFeedback(scanBtn);
        bar.addView(scanBtn, new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));

        TextView btn = new TextView(context);
        btn.setText("搜索");
        btn.setTextColor(Theme.whiteOrDarkText(context));
        btn.setTextSize(13);
        btn.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.gradient(Theme.accentStart(context), Theme.accentEnd(context), 18, context));
        btn.setPadding(Ui.dp(context, 16), Ui.dp(context, 7), Ui.dp(context, 16), Ui.dp(context, 7));
        btn.setOnClickListener(v -> Actions.openNativeSearch(context, null));
        Ui.pressFeedback(btn);
        bar.addView(btn);

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 48));
        blp.bottomMargin = Ui.dp(context, 12);
        content.addView(bar, blp);
    }

    private FrameLayout iconButton(int iconType, int color, int iconDp, int touchDp) {
        FrameLayout wrap = new FrameLayout(context);
        IconView icon = new IconView(context, iconType, color);
        int is = Ui.dp(context, iconDp);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(is, is);
        lp.gravity = Gravity.CENTER;
        wrap.addView(icon, lp);
        wrap.setMinimumWidth(Ui.dp(context, touchDp));
        return wrap;
    }

    // ------------------------------------------------------------------
    // 快捷网址
    // ------------------------------------------------------------------

    private void buildLinksCard() {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.roundedStroke(Theme.card(context), 22, Theme.line(context), 1, context));
        card.setElevation(Ui.dp(context, 2));
        card.setPadding(Ui.dp(context, 6), Ui.dp(context, 12), Ui.dp(context, 6), Ui.dp(context, 12));

        linksGrid.setColumnCount(4);
        card.addView(linksGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(context, 12);
        content.addView(card, clp);
        rebuildLinks();
    }

    private void rebuildLinks() {
        linksGrid.removeAllViews();
        JSONArray arr = Config.getQuickLinks();
        int count = Math.min(arr.length(), Config.MAX_QUICK_LINKS);
        linksGrid.setRowCount(count > 4 ? 2 : 1);
        if (count == 0) {
            LinearLayout emptyCell = new LinearLayout(context);
            emptyCell.setOrientation(LinearLayout.HORIZONTAL);
            emptyCell.setGravity(Gravity.CENTER);
            emptyCell.setBackground(Ui.rounded(context, Theme.chip(context), 14, 0, 0));
            emptyCell.setPadding(Ui.dp(context, 12), Ui.dp(context, 16), Ui.dp(context, 12), Ui.dp(context, 16));
            TextView tv = new TextView(context);
            tv.setText("+ 添加快捷网址（在设置中管理）");
            tv.setTextColor(Theme.accent(context));
            tv.setTextSize(13);
            tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            emptyCell.addView(tv);
            emptyCell.setOnClickListener(v -> Actions.openSettings(context));
            Ui.pressFeedback(emptyCell);
            GridLayout.LayoutParams elp = new GridLayout.LayoutParams();
            elp.width = 0;
            elp.columnSpec = GridLayout.spec(0, 4, 1f);
            elp.rowSpec = GridLayout.spec(0);
            linksGrid.addView(emptyCell, elp);
            return;
        }
        int iconDp = count <= 4 ? 52 : 46;
        for (int i = 0; i < count; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final int index = i;
            final String name = o.optString("name", "链接");
            final String url = o.optString("url", "");

            LinearLayout cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(Ui.dp(context, 2), Ui.dp(context, 4), Ui.dp(context, 2), Ui.dp(context, 4));
            cell.setClickable(true);

            FaviconView icon = new FaviconView(context, iconDp);
            icon.bind(name, url, o.optString("icon", ""), o.optString("iconData", ""));
            cell.addView(icon, new LinearLayout.LayoutParams(Ui.dp(context, iconDp), Ui.dp(context, iconDp)));

            TextView tv = new TextView(context);
            tv.setText(name);
            tv.setTextColor(Theme.iconTitle(context));
            tv.setTextSize(11.5f);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = Ui.dp(context, 6);
            cell.addView(tv, tlp);

            cell.setOnClickListener(v -> Actions.openUrl(context, url));
            cell.setOnLongClickListener(v -> {
                showLinkMenu(index, name);
                return true;
            });
            Ui.pressFeedback(cell);

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            glp.columnSpec = GridLayout.spec(i % 4, 1f);
            glp.rowSpec = GridLayout.spec(i / 4);
            glp.setMargins(0, Ui.dp(context, 3), 0, Ui.dp(context, 3));
            linksGrid.addView(cell, glp);
        }
    }

    private void showLinkMenu(final int index, final String name) {
        Ui.menu(context, name, new String[]{"编辑", "置顶", "删除"}, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.dismiss();
                if (which == 0) {
                    editLink(index);
                } else if (which == 1) {
                    moveLinkToFront(index);
                } else {
                    Ui.confirm(context, "删除快捷网址", "确定删除「" + name + "」吗？", "删除", new Runnable() {
                        @Override
                        public void run() {
                            writeLinks(removeAt(Config.getQuickLinks(), index));
                            Actions.toast(context, "已删除「" + name + "」");
                        }
                    });
                }
            }
        });
    }

    private void editLink(final int index) {
        JSONArray arr = Config.getQuickLinks();
        JSONObject existing = index >= 0 ? arr.optJSONObject(index) : null;
        LinkEditDialog.show(context, index, existing, arr.length(),
                () -> Actions.pickIconFromGallery(context),
                (idx, item) -> {
                    JSONArray cur = Config.getQuickLinks();
                    JSONArray next = new JSONArray();
                    if (idx >= 0) {
                        for (int j = 0; j < cur.length(); j++) next.put(j == idx ? item : cur.opt(j));
                    } else {
                        for (int j = 0; j < cur.length(); j++) next.put(cur.opt(j));
                        next.put(item);
                    }
                    writeLinks(next);
                });
    }

    private void moveLinkToFront(int index) {
        JSONArray arr = Config.getQuickLinks();
        if (index <= 0 || index >= arr.length()) return;
        JSONArray next = new JSONArray();
        next.put(arr.opt(index));
        for (int j = 0; j < arr.length(); j++) {
            if (j != index) next.put(arr.opt(j));
        }
        writeLinks(next);
        Actions.toast(context, "已置顶");
    }

    private static JSONArray removeAt(JSONArray arr, int index) {
        JSONArray next = new JSONArray();
        for (int j = 0; j < arr.length(); j++) {
            if (j != index) next.put(arr.opt(j));
        }
        return next;
    }

    private void writeLinks(JSONArray arr) {
        Config.set(context, Config.KEY_QUICK_LINKS, arr.toString());
        rebuildLinks();
    }

    // ------------------------------------------------------------------
    // 常用功能与精选发现
    // ------------------------------------------------------------------

    private void buildQuickFunctions() {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setBackground(Ui.roundedStroke(Theme.card(context), 22, Theme.line(context), 1, context));
        card.setElevation(Ui.dp(context, 2));
        card.setPadding(Ui.dp(context, 6), Ui.dp(context, 10), Ui.dp(context, 6), Ui.dp(context, 10));

        addQuickFunction(card, "收藏", IconView.HEART, 0xFFFF4D6A, 0xFFFFEEF1, "ext:lp:lp_favor");
        addQuickFunction(card, "历史", IconView.CLOCK, 0xFF2D6CFF, 0xFFEEF3FF, "ext:history");
        addQuickFunction(card, "下载", IconView.DOWNLOAD, 0xFF00A862, 0xFFE8F8F1, "downloads");
        addQuickFunction(card, "UC设置", IconView.SLIDERS, 0xFFFF7A00, 0xFFFFF2E6, "uc_settings");

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(context, 16);
        content.addView(card, clp);
    }

    private void addQuickFunction(LinearLayout parent, String label, int iconType, int color, int bgColor, final String cmd) {
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(0, Ui.dp(context, 2), 0, Ui.dp(context, 2));
        item.setClickable(true);
        item.addView(Ui.iconTile(context, iconType, color, tileBg(bgColor), 40, 20, 14),
                new LinearLayout.LayoutParams(Ui.dp(context, 40), Ui.dp(context, 40)));

        TextView tv = new TextView(context);
        tv.setText(label);
        tv.setTextColor(Theme.iconTitle(context));
        tv.setTextSize(11.5f);
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(context, 5);
        item.addView(tv, tlp);

        item.setOnClickListener(v -> runShortcut(cmd));
        Ui.pressFeedback(item);
        parent.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    private int tileBg(int lightBg) {
        if (!Theme.isDark(context)) return lightBg;
        return blend(Theme.card(context), lightBg, 0.26f);
    }

    private static int blend(int from, int to, float t) {
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }

    private void runShortcut(String cmd) {
        if ("uc_settings".equals(cmd)) {
            Actions.openUcSettings(context);
        } else if ("downloads".equals(cmd)) {
            Actions.openDownloads(context);
        } else if (cmd != null && !Actions.runExt(context, cmd)) {
            Actions.toast(context, "当前版本不支持该快捷功能");
        }
    }

    private void buildFeedSection() {
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(context, 2), 0, Ui.dp(context, 2), 0);

        View bar = new View(context);
        bar.setBackground(Ui.rounded(context, Theme.accent(context), 2, 0, 0));
        header.addView(bar, new LinearLayout.LayoutParams(Ui.dp(context, 4), Ui.dp(context, 16)));

        TextView title = new TextView(context);
        title.setText("精选发现");
        title.setTextColor(Theme.text(context));
        title.setTextSize(16);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(context, 8);
        header.addView(title, tlp);

        LinearLayout shuffle = new LinearLayout(context);
        shuffle.setOrientation(LinearLayout.HORIZONTAL);
        shuffle.setGravity(Gravity.CENTER_VERTICAL);
        shuffle.setBackground(Ui.roundedStroke(Theme.card(context), 14, Theme.line(context), 1, context));
        shuffle.setPadding(Ui.dp(context, 10), Ui.dp(context, 5), Ui.dp(context, 10), Ui.dp(context, 5));
        shuffle.addView(new IconView(context, IconView.REFRESH, Theme.accent(context)),
                new LinearLayout.LayoutParams(Ui.dp(context, 13), Ui.dp(context, 13)));
        TextView st = new TextView(context);
        st.setText("换一换");
        st.setTextColor(Theme.accent(context));
        st.setTextSize(11.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(context, 4);
        shuffle.addView(st, slp);
        shuffle.setOnClickListener(v -> {
            feedOffset++;
            rebuildFeed();
        });
        Ui.pressFeedback(shuffle);
        header.addView(shuffle);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(context, 8);
        content.addView(header, hlp);
        feedHeader = header;

        categoryBar.setOrientation(LinearLayout.HORIZONTAL);
        categoryBar.setGravity(Gravity.CENTER_VERTICAL);
        HorizontalScrollView catScroll = new HorizontalScrollView(context);
        catScroll.setHorizontalScrollBarEnabled(false);
        catScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        catScroll.addView(categoryBar, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams cslp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cslp.bottomMargin = Ui.dp(context, 10);
        content.addView(catScroll, cslp);
        feedCatScroll = catScroll;
        rebuildCategories();

        feedGrid.setColumnCount(2);
        content.addView(feedGrid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rebuildFeed();
    }

    private void rebuildCategories() {
        categoryBar.removeAllViews();
        for (final String cat : NativeCore.categories()) {
            TextView chip = new TextView(context);
            chip.setText(cat);
            boolean active = cat.equals(feedCategory);
            chip.setTextColor(active ? Theme.whiteOrDarkText(context) : Theme.sub(context));
            chip.setTextSize(12);
            chip.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            chip.setBackground(active
                    ? Ui.rounded(context, Theme.accent(context), 14, 0x00000000, 0)
                    : Ui.roundedStroke(Theme.card(context), 14, Theme.chipBorder(context), 1, context));
            chip.setPadding(Ui.dp(context, 13), Ui.dp(context, 6), Ui.dp(context, 13), Ui.dp(context, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(context, 7);
            chip.setOnClickListener(v -> {
                feedCategory = cat;
                feedOffset = 0;
                Config.set(context, Config.KEY_FEED_CATEGORY, cat);
                rebuildCategories();
                rebuildFeed();
            });
            Ui.pressFeedback(chip);
            categoryBar.addView(chip, lp);
        }
    }

    private void rebuildFeed() {
        feedGrid.removeAllViews();
        JSONArray arr = NativeCore.items(feedOffset, "全部".equals(feedCategory) ? "" : feedCategory);
        int count = Math.min(arr.length(), "全部".equals(feedCategory) ? 16 : arr.length());
        int vis = count > 0 ? VISIBLE : GONE;
        feedHeader.setVisibility(vis);
        feedCatScroll.setVisibility(vis);
        feedGrid.setVisibility(vis);
        if (count == 0) return;

        int gap = Ui.dp(context, 10);
        for (int i = 0; i < count; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            feedGrid.addView(feedCard(o), feedCellParams(i, gap));
        }
    }

    private View feedCard(JSONObject o) {
        String name = o.optString("name", "");
        String subtitle = o.optString("subtitle", "");
        String tag = o.optString("tag", "");
        final String url = o.optString("url", "");
        int color = parseColor(o.optString("color"), Theme.accent(context));
        int bg = Theme.isDark(context)
                ? Theme.accentLight(context)
                : parseColor(o.optString("bg"), Theme.accentLight(context));
        int iconSizeDp = 36;

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.roundedStroke(Theme.card(context), 18, Theme.line(context), 1, context));
        card.setElevation(Ui.dp(context, 1.5f));
        card.setPadding(Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 12), Ui.dp(context, 10));
        card.setClickable(true);

        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        FaviconView icon = new FaviconView(context, iconSizeDp);
        icon.bind(name, url, o.optString("iconKey", ""));
        top.addView(icon, new LinearLayout.LayoutParams(Ui.dp(context, iconSizeDp), Ui.dp(context, iconSizeDp)));

        TextView tagTv = new TextView(context);
        tagTv.setText(tag);
        tagTv.setTextColor(color);
        tagTv.setTextSize(10);
        tagTv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        tagTv.setBackground(Ui.rounded(context, bg, 8, 0x00000000, 0));
        tagTv.setPadding(Ui.dp(context, 7), Ui.dp(context, 2), Ui.dp(context, 7), Ui.dp(context, 2));
        LinearLayout.LayoutParams tagLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagLp.leftMargin = Ui.dp(context, 8);
        top.addView(tagTv, tagLp);

        top.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(new IconView(context, IconView.CHEVRON, Theme.chevron(context)),
                new LinearLayout.LayoutParams(Ui.dp(context, 12), Ui.dp(context, 12)));
        card.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(context);
        title.setText(name);
        title.setTextColor(Theme.text(context));
        title.setTextSize(13.5f);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tl.topMargin = Ui.dp(context, 10);
        tl.bottomMargin = Ui.dp(context, 4);
        card.addView(title, tl);

        TextView source = new TextView(context);
        source.setText(subtitle);
        source.setTextColor(Theme.sub(context));
        source.setTextSize(10.5f);
        source.setSingleLine(true);
        source.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(source, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.setOnClickListener(v -> Actions.openUrl(context, url));
        Ui.pressFeedback(card);
        return card;
    }

    private GridLayout.LayoutParams feedCellParams(int i, int gap) {
        GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
        glp.width = 0;
        glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        glp.columnSpec = GridLayout.spec(i % 2, 1f);
        glp.rowSpec = GridLayout.spec(i / 2);
        int half = gap / 2;
        glp.setMargins(i % 2 == 0 ? 0 : half, 0, i % 2 == 0 ? half : 0, gap);
        return glp;
    }

    private static int parseColor(String s, int def) {
        try {
            return Color.parseColor(s);
        } catch (Throwable t) {
            return def;
        }
    }
}
