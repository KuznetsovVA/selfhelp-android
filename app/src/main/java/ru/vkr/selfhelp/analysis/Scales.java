package ru.vkr.selfhelp.analysis;

import java.util.Locale;

/**
 * Опросники GAD-7 и PHQ-9 с автоматическим подсчётом баллов.
 * Варианты ответов: 0 — совсем нет, 1 — несколько дней,
 * 2 — больше половины дней, 3 — почти каждый день.
 */
public final class Scales {

    public static final String[] OPTIONS = {
            "Совсем нет",
            "Несколько дней",
            "Больше половины дней",
            "Почти каждый день",
    };

    public static final String[] GAD7_QUESTIONS = {
            "Нервозность, тревога или взвинченность",
            "Неспособность остановить или контролировать беспокойство",
            "Слишком сильное беспокойство о разных вещах",
            "Трудности с расслаблением",
            "Настолько сильное беспокойство, что трудно усидеть на месте",
            "Раздражительность",
            "Чувство страха, будто случится что-то ужасное",
    };

    public static final String[] PHQ9_QUESTIONS = {
            "Низкий интерес или удовольствие от занятий",
            "Плохое настроение, подавленность или безнадёжность",
            "Трудности с засыпанием, сонливость или слишком долгий сон",
            "Усталость или нехватка энергии",
            "Плохой аппетит или переедание",
            "Плохое мнение о себе, чувство неудачи",
            "Трудности с концентрацией",
            "Заторможенность движений или речи либо беспокойство",
            "Мысли о самоповреждении или о том, что лучше умереть",
    };

    public static final String INSTRUCTION =
            "Как часто за последние 2 недели вас беспокоили следующие проблемы?";

    private Scales() {
    }

    public static String[] questions(String scale) {
        return "gad7".equals(scale) ? GAD7_QUESTIONS : PHQ9_QUESTIONS;
    }

    public static String title(String scale) {
        return "gad7".equals(scale)
                ? "GAD-7 — оценка уровня тревоги"
                : "PHQ-9 — оценка уровня депрессии";
    }

    /** Интерпретация суммы баллов. */
    public static String interpret(String scale, int score) {
        if ("gad7".equals(scale)) {
            if (score <= 4) return "Минимальная тревожность";
            if (score <= 9) return "Лёгкая тревожность";
            if (score <= 14) return "Умеренная тревожность";
            return "Тяжёлая тревожность";
        } else {
            if (score <= 4) return "Минимальная выраженность";
            if (score <= 9) return "Лёгкая выраженность";
            if (score <= 14) return "Умеренная выраженность";
            if (score <= 19) return "Умеренно тяжёлая выраженность";
            return "Тяжёлая выраженность";
        }
    }

    /** Кризисные признаки: тяжёлая тревога либо положительный ответ на 9-й вопрос. */
    public static boolean isCrisis(String scale, int[] answers, int score) {
        if ("gad7".equals(scale)) {
            return score >= 15;
        }
        return answers.length >= 9 && answers[8] > 0;
    }

    public static int sum(int[] answers) {
        int s = 0;
        for (int a : answers) s += a;
        return s;
    }

    public static String format(String scale, int score) {
        return String.format(Locale.getDefault(), "%d — %s", score, interpret(scale, score));
    }
}
