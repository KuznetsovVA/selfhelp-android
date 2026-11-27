package ru.vkr.selfhelp.analysis;

/** Локальный анализ дерева решений. Работает без интернета. */
public class LocalAnalyzer implements Analyzer {

    @Override
    public DecisionTreeAnalyzer.Result analyze(String text) {
        return DecisionTreeAnalyzer.analyze(text);
    }

    @Override
    public DecisionTreeAnalyzer.Result analyze(String text, int mood) {
        return DecisionTreeAnalyzer.analyze(text, mood);
    }

    @Override
    public String name() {
        return "на устройстве";
    }
}
