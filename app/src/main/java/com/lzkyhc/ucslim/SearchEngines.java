package com.lzkyhc.ucslim;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 搜索引擎：内置常用引擎 + 动态合并 UC 浏览器 CMS 下发的原生搜索引擎。
 * 选择引擎时同步写入 UC 原生 KEY_SEARCH_ENGINE_CUR，使原生搜索界面立即使用对应引擎。
 */
public final class SearchEngines {
    public static final String DEFAULT = "shenma";

    private static final String[] IDS = {
            "shenma", "baidu", "bing", "sogou", "google", "360", "quark", "toutiao"
    };
    private static final String[] LABELS = {
            "神马", "百度", "必应", "搜狗", "谷歌", "360", "夸克", "头条"
    };

    private SearchEngines() {
    }

    public static final class Item {
        public final String id;
        public final String label;
        public final boolean nativeEngine;

        Item(String id, String label, boolean nativeEngine) {
            this.id = id;
            this.label = label;
            this.nativeEngine = nativeEngine;
        }
    }

    /**
     * 清洗引擎 ID：过滤空值与含非 ASCII（中文等）的伪引擎标识，合法 ASCII 引擎 ID 原样返回。
     * 原生引擎可能是非内置的合法 ID（如 ucsearch），不应被强制回落；只有完全非法时才回默认。
     */
    public static String normalize(String id) {
        if (id != null) {
            String s = id.trim();
            if (!s.isEmpty()) {
                boolean ascii = true;
                for (int i = 0; i < s.length(); i++) {
                    if (s.charAt(i) > 0x7F) { ascii = false; break; }
                }
                if (ascii) return s;
            }
        }
        return DEFAULT;
    }

    public static String label(String id) {
        String n = normalize(id);
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(n)) return LABELS[i];
        }
        return n;
    }

    /** 合并 UC 原生引擎与内置引擎，按名称去重并保持原生优先。 */
    public static List<Item> all(Context context) {
        List<Item> out = new ArrayList<>();
        Set<String> covered = new HashSet<>();
        String currentId = Config.searchEngine();
        List<NativeSearchBridge.Engine> natives = NativeSearchBridge.engines(context);
        for (NativeSearchBridge.Engine e : natives) {
            String id = e.id.trim();
            String clean = e.name == null ? "" : e.name.replace(" ", "").trim();
            String builtinId = builtinIdByName(clean);
            String label = builtinId != null ? label(builtinId) : (clean.isEmpty() ? id : clean);
            if (builtinId != null) covered.add(builtinId);
            if (!contains(out, id)) out.add(new Item(id, label, true));
        }
        for (int i = 0; i < IDS.length; i++) {
            if (!covered.contains(IDS[i]) && !contains(out, IDS[i])) {
                out.add(new Item(IDS[i], LABELS[i], false));
            }
        }
        if (!contains(out, currentId)) {
            out.add(0, new Item(currentId, currentId, false));
        }
        return out;
    }

    private static String builtinIdByName(String name) {
        if ("头条搜索".equals(name)) return "toutiao";
        for (int i = 0; i < LABELS.length; i++) {
            if (LABELS[i].equals(name)) return IDS[i];
        }
        return null;
    }

    public static String displayLabel(Context context, String id) {
        for (Item item : all(context)) {
            if (item.id.equals(id)) return item.label;
        }
        return label(id);
    }

    private static boolean contains(List<Item> list, String id) {
        for (Item item : list) {
            if (item.id.equals(id)) return true;
        }
        return false;
    }
}
