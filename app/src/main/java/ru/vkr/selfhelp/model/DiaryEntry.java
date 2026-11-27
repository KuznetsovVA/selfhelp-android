package ru.vkr.selfhelp.model;

/** Запись дневника с результатом анализа. */
public class DiaryEntry {
    public long id;
    public String text;
    public int mood;            // 1..10, 0 — не задано
    public String createdAt;    // ISO-подобная строка

    // Результат анализа
    public String sentiment = "neutral";  // positive | negative | neutral
    public float sentimentScore;          // -1..1
    public java.util.List<String> distortions = new java.util.ArrayList<>();
    public java.util.List<String> triggers = new java.util.ArrayList<>();
    public int techniqueId;
    public String summary = "";

    public DiaryEntry() {
    }

    public DiaryEntry(String text, int mood, String createdAt) {
        this.text = text;
        this.mood = mood;
        this.createdAt = createdAt;
    }
}
