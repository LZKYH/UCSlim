package com.lzkyhc.ucslim;

import android.content.Context;
import android.widget.LinearLayout;

/**
 * 四个核心精简开关的统一数据与渲染，供独立设置页、进程内设置面板与极简「我的」页共用，
 * 保证三处文案、图标、配色与行为完全一致。
 */
final class FeatureRows {
    interface Source {
        boolean get(String key);

        void set(String key, boolean value);
    }

    private static final String[][] ROWS = {
            {"去广告", "跳过开屏广告，过滤资讯流广告与网页广告", Config.KEY_AD_BLOCK},
            {"简洁主页", "替换为清爽主页，含官方图标快捷网址与精选发现", Config.KEY_CLEAN_HOME},
            {"隐藏导航栏「短剧」", "从底部导航栏移除「短剧」入口", Config.KEY_HIDE_DRAMA_TAB},
            {"极简「我的」页", "开启用精简页替换原版「我的」页；关闭恢复原版并保留设置入口", Config.KEY_SIMPLE_MINE}
    };
    private static final int[] ICONS = {IconView.SHIELD, IconView.HOME, IconView.DRAMA, IconView.SPARKLE};
    private static final int[] COLORS = {0xFFFF6A00, 0xFF2D6CFF, 0xFFFB7299, 0xFF7B61FF};
    private static final int[] BGS = {0xFFFFF0E4, 0xFFEEF3FF, 0xFFFFF0F5, 0xFFF1EEFF};

    private FeatureRows() {
    }

    static int total() {
        return ROWS.length;
    }

    static int countEnabled() {
        int n = 0;
        for (String[] row : ROWS) {
            if (Config.getBool(row[2])) n++;
        }
        return n;
    }

    /** 向卡片追加全部分隔线 + 开关行。 */
    static void add(LinearLayout card, Context c, final Source source) {
        for (int i = 0; i < ROWS.length; i++) {
            final String key = ROWS[i][2];
            if (i > 0) card.addView(Ui.divider(c, 45));
            card.addView(Ui.switchRow(c, ROWS[i][0], ROWS[i][1], source.get(key),
                    ICONS[i], COLORS[i], BGS[i], new ToggleView.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(ToggleView view, boolean checked) {
                            source.set(key, checked);
                        }
                    }));
        }
    }
}