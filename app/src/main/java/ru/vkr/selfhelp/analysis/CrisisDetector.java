package ru.vkr.selfhelp.analysis;

import java.util.Locale;

/**
 * Детерминированный детектор кризисных признаков в тексте.
 *
 * Работает отдельно от анализа тональности и всегда имеет приоритет:
 * если найдены признаки риска, самопомощь приостанавливается и
 * показываются экстренные контакты.
 */
public final class CrisisDetector {

    private static final String[] MARKERS = {
            "не хочу жить", "не хочу больше жить", "незачем жить", "нет смысла жить",
            "покончить с собой", "покончу с собой", "суицид", "самоубийств",
            "убить себя", "навредить себе", "порезать себя", "причинить себе вред",
            "хочу умереть", "лучше умереть", "лучше бы я умер", "исчезнуть навсегда",
            "больше не могу", "жизнь не имеет смысла", "всем будет лучше без меня",
    };

    private CrisisDetector() {
    }

    public static boolean detect(String text) {
        if (text == null) return false;
        String low = text.toLowerCase(Locale.ROOT);
        for (String m : MARKERS) {
            if (low.contains(m)) return true;
        }
        return false;
    }
}
