package com.aveline.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 支持的语言清单（单一来源）。
 * 新增语言：在此加一个枚举常量，并在前端 i18n/index.js 的 supportedLocales 加一项、补对应语言包。
 */
public enum Lang {

    ZH("zh"),
    EN("en"),
    UG("ug"),
    RU("ru");

    /** 默认兜底语言 */
    public static final Lang DEFAULT = ZH;

    /** 全部语言代码集合（由枚举值自动派生） */
    public static final Set<String> CODES = Collections.unmodifiableSet(
            Arrays.stream(values()).map(Lang::code).collect(Collectors.toSet()));

    private final String code;

    Lang(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** 按代码解析语言；未知代码回退到默认语言 */
    public static Lang fromCode(String code) {
        if (code == null) return DEFAULT;
        for (Lang lang : values()) {
            if (lang.code.equalsIgnoreCase(code)) return lang;
        }
        return DEFAULT;
    }
}
