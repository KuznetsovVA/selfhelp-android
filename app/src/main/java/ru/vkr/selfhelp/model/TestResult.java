package ru.vkr.selfhelp.model;

/** Результат прохождения опросника GAD-7 или PHQ-9. */
public class TestResult {
    public long id;
    public String scale;        // gad7 | phq9
    public int[] answers;
    public int score;
    public String level;
    public boolean crisis;
    public String createdAt;

    public TestResult(String scale, int[] answers, int score, String level,
                      boolean crisis, String createdAt) {
        this.scale = scale;
        this.answers = answers;
        this.score = score;
        this.level = level;
        this.crisis = crisis;
        this.createdAt = createdAt;
    }
}
