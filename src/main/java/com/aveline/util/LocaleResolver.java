package com.aveline.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 多语言解析：从嵌套 Map/List 中按 locale 解析出文案。
 * 规则：若某 Map 的 key 仅为语言码，则视为多语言对象，取对应 locale 的字符串（缺则回退默认语言）。
 * 语言清单由 {@link Lang} 单一维护。
 */
public final class LocaleResolver {

    private static final String FALLBACK = Lang.DEFAULT.code();
    private static final java.util.Set<String> LOCALE_KEYS = Lang.CODES;

    private LocaleResolver() {}

    /**
     * 判断 map 是否为“多语言对象”（仅含语言码键）
     */
    public static boolean isI18nMap(Map<String, Object> map) {
        if (map == null || map.isEmpty()) return false;
        for (String key : map.keySet()) {
            if (!LOCALE_KEYS.contains(key)) return false;
        }
        return true;
    }

    /**
     * 从多语言对象中取指定 locale 的值（可为 String 或 List 等，保持原类型）
     * 若该 locale 无值或为空集合，则回退到 zh。
     */
    @SuppressWarnings("unchecked")
    public static Object valueForLocale(Object value, String locale) {
        if (value == null) return null;
        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            if (!isI18nMap(map)) return value;
            String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : FALLBACK;
            Object v = map.get(loc);
            if (v == null || (v instanceof List && ((List<?>) v).isEmpty())) {
                v = map.get(FALLBACK);
            }
            return v;
        }
        return value;
    }

    /**
     * 从多语言对象中取指定 locale 的字符串（兼容旧用法）
     */
    public static String textForLocale(Object value, String locale) {
        Object v = valueForLocale(value, locale);
        return v != null ? v.toString() : "";
    }

    /**
     * 对任意值按 locale 做深度解析：多语言对象替换为字符串，其余递归处理 Map/List。
     */
    @SuppressWarnings("unchecked")
    public static Object resolve(Object value, String locale) {
        if (value == null) return null;
        String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : FALLBACK;

        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            if (isI18nMap(map)) {
                return valueForLocale(map, loc);
            }
            Map<String, Object> out = new LinkedHashMap<>(map.size());
            for (Map.Entry<String, Object> e : map.entrySet()) {
                out.put(e.getKey(), resolve(e.getValue(), locale));
            }
            return out;
        }
        if (value instanceof List) {
            List<Object> list = (List<Object>) value;
            List<Object> out = new ArrayList<>(list.size());
            for (Object item : list) {
                out.add(resolve(item, locale));
            }
            return out;
        }
        return value;
    }
}
