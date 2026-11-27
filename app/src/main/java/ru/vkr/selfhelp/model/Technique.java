package ru.vkr.selfhelp.model;

/** Техника КПТ из базы знаний. */
public class Technique {
    public final int id;
    public final String title;
    public final String category;
    public final String[] targets;
    public final String description;
    public final String[] steps;
    public final int durationMin;

    /** Библиографический источник методики. */
    public final String source;

    public Technique(int id, String title, String category, String[] targets,
                     String description, String[] steps, int durationMin, String source) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.targets = targets;
        this.description = description;
        this.steps = steps;
        this.durationMin = durationMin;
        this.source = source;
    }
}
