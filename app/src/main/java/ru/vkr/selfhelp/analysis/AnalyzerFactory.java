package ru.vkr.selfhelp.analysis;

import ru.vkr.selfhelp.data.Database;

/**
 * Выбор источника анализа.
 *
 * Основной режим — локальное дерево решений. При заданном адресе сервера
 * анализ выполняет серверная часть, а локальный вариант используется
 * как резерв при ошибке связи.
 */
public final class AnalyzerFactory {

    public static final String KEY_MODE = "analyzer_mode";      // local | server
    public static final String KEY_SERVER = "server_url";
    public static final String KEY_TOKEN = "server_token";

    private AnalyzerFactory() {
    }

    public static boolean isServerMode(Database db) {
        return "server".equals(db.getSetting(KEY_MODE, "local"));
    }

    public static void setServerMode(Database db, boolean server) {
        db.setSetting(KEY_MODE, server ? "server" : "local");
    }

    public static Analyzer get(Database db) {
        if (isServerMode(db)) {
            String url = db.getSetting(KEY_SERVER, "");
            if (!url.isEmpty()) {
                return new RemoteAnalyzer(url, db.getSetting(KEY_TOKEN, ""));
            }
        }
        return new LocalAnalyzer();
    }

    /**
     * Анализ с резервным вариантом: если сервер недоступен, считаем локально,
     * чтобы пользователь всегда получал результат.
     */
    public static DecisionTreeAnalyzer.Result analyzeWithFallback(Database db, String text,
                                                                  boolean[] usedFallback) {
        return analyzeWithFallback(db, text, 0, usedFallback);
    }

    /**
     * Анализ с учётом самооценки настроения.
     *
     * Настроение обрабатывается локально: сравнение словесного фона
     * и самоотчёта не требует сервера.
     */
    public static DecisionTreeAnalyzer.Result analyzeWithFallback(Database db, String text,
                                                                  int mood,
                                                                  boolean[] usedFallback) {
        Analyzer primary = get(db);
        try {
            DecisionTreeAnalyzer.Result r = primary.analyze(text);
            // Самооценку и расхождение всегда считаем локально
            applyMood(r, mood);
            return r;
        } catch (Exception e) {
            if (usedFallback != null) usedFallback[0] = true;
            return new LocalAnalyzer().analyze(text, mood);
        }
    }

    /** Дополняет результат сервера данными о самооценке. */
    private static void applyMood(DecisionTreeAnalyzer.Result r, int mood) {
        r.mood = mood;
        r.discrepancy = DecisionTreeAnalyzer.evaluateDiscrepancy(r.sentiment, mood);
    }
}
