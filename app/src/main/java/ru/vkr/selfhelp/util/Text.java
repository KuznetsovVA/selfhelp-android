package ru.vkr.selfhelp.util;

import java.util.List;

/** Строковые утилиты, совместимые с любыми версиями Android. */
public final class Text {

    private Text() {
    }

    /** Склеивает список через запятую: аналог String.join(", ", list). */
    public static String join(List<String> items) {
        if (items == null || items.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    /** Склеивает массив через запятую: аналог String.join(", ", array). */
    public static String join(String[] items) {
        if (items == null || items.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(items[i]);
        }
        return sb.toString();
    }
}
