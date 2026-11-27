package ru.vkr.selfhelp.analysis;

/**
 * Интерфейс анализатора записей.
 *
 * Позволяет заменить локальный анализ на серверный без изменения экранов:
 * экран работает с этим интерфейсом, а реализация выбирается в настройках.
 */
public interface Analyzer {

    DecisionTreeAnalyzer.Result analyze(String text) throws Exception;

    /**
     * Анализ с учётом самооценки настроения (1..10; 0 — не указана).
     * По умолчанию самооценка игнорируется — переопределяют те реализации,
     * которые умеют её учитывать.
     */
    default DecisionTreeAnalyzer.Result analyze(String text, int mood) throws Exception {
        return analyze(text);
    }

    /** Человекочитаемое имя источника — для интерфейса. */
    String name();
}
