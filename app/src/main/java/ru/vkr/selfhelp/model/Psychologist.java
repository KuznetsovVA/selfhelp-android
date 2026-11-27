package ru.vkr.selfhelp.model;

/** Специалист каталога. */
public class Psychologist {
    public final int id;
    public final String name;
    public final String specialization;
    public final String format;
    public final int priceRub;
    public final int experienceYears;
    public final float rating;

    public Psychologist(int id, String name, String specialization, String format,
                        int priceRub, int experienceYears, float rating) {
        this.id = id;
        this.name = name;
        this.specialization = specialization;
        this.format = format;
        this.priceRub = priceRub;
        this.experienceYears = experienceYears;
        this.rating = rating;
    }
}
