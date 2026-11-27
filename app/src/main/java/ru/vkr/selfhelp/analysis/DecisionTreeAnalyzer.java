package ru.vkr.selfhelp.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Анализ записи дневника деревом решений.
 *
 * Используется вместо нейронной сети: каждое решение — проверка набора
 * признаков. Правила заданы явно, поэтому результат воспроизводим и объясним.
 *
 * Дерево:
 *   1. Нормализация текста и разбиение на слова.
 *   2. Тональность: подсчёт маркеров с учётом отрицаний.
 *   3. Коррекция по самооценке настроения (расхождение текста и оценки).
 *   4. Когнитивные искажения (8 классов).
 *   5. Триггеры (7 тем).
 *   6. Подбор техники КПТ.
 */
public final class DecisionTreeAnalyzer {

    // ---------------------------------------------------------------- //
    //  Словари признаков
    // ---------------------------------------------------------------- //

    /** Положительные маркеры. Стемы: срабатывают на любые окончания. */
    private static final String[] POSITIVE = {
            // эмоции
            "рад", "радост", "счастл", "довол", "весел", "восторг", "восхищ",
            "приятн", "хорош", "отличн", "замечательн", "прекрасн", "супер",
            "классн", "здоров", "кайф", "удовольств", "наслажд",
            // состояния
            "споко", "уверен", "благодар", "легч", "облегч", "тепл", "уютн",
            "комфортн", "надежд", "вдохнов", "энерг", "бодр", "сил",
            "отдохн", "выспал", "восстанов", "лучш", "лучше", "полегч",
            "полегча", "наладил", "настроени", "настрой",
            // события
            "получил", "получит", "справ", "удал", "успе", "достиг", "побед",
            "похвал", "хвал", "одобр", "поддержк", "поддержал", "помог",
            "договор", "разреш", "решил", "законч", "сдал", "сдал",
            "прогресс", "продвиж", "улучш", "полегч", "проясн",
            // отношения
            "любл", "люб", "нравит", "друж", "забот", "обнял", "близк",
            "встрет", "попрощал", "помир", "понял", "поняла",
    };

    /** Отрицательные маркеры. */
    private static final String[] NEGATIVE = {
            // тревога и страх
            "тревог", "тревож", "страшн", "страх", "боюсь", "боял", "паник",
            "испуг", "ужас", "кошмар", "напряж", "нервнич", "нервн", "стресс",
            "волну", "пережива", "беспокой", "паник",
            // подавленность
            "груст", "печал", "тоск", "уныл", "подавл", "депресс", "безнадёж",
            "безнадеж", "опустош", "апати", "безразлич", "пуст", "тошн",
            "мерзк", "отвратит", "противн",
            // злость
            "злюсь", "зл", "раздраж", "бесит", "бесил", "гнев", "ярост",
            "обид", "обижен", "задет", "унижен",
            // усталость
            "устал", "устав", "выгор", "выгора", "измотан", "истощ", "вымат",
            "измуч", "обессил", "нет сил", "без сил", "выжат",
            // боль и слёзы
            "плак", "плачу", "рёву", "реву", "слез", "слёз", "больн", "болит",
            "тяжел", "тяжк", "невыносим", "терпеть", "не могу",
            // одиночество
            "одинок", "одиноч", "никому", "ненужн", "покинут", "брошен",
            // конфликты и неудачи
            "ссор", "поруга", "ругал", "конфликт", "скандал", "наора", "кричал",
            "провал", "неуда", "не получилось", "ошиб", "опозда",
            "отказ", "отверг", "уволь", "двойк", "долг",
            "расстал", "развел", "развёл", "бросил", "кинул", "измен",
            "потерял", "потеря", "ушёл", "ушел", "ушла",
            "наказан", "отчитал", "раскритикова", "поругал",
            // здоровье
            "бессон", "не сплю", "не спал", "не выспал", "боле", "заболе",
            "тошнит", "голов", "температур",
            // общее
            "плохо", "плох", "плохи", "хуж", "неудач", "разочаров", "жаль",
            "стыдн", "стыд", "вина", "виноват", "жалк", "ущерб", "бесполез",
            "бессмысл", "безнадёг", "отчая", "безысход", "тупик",
            // бездействие и потеря интереса
            "ничего не делал", "ничего не хочу", "не хочу ничего",
            "лень", "лениво", "прокрастин", "откладыва", "не могу заставить",
            "не тянет", "пропал интерес", "скучно", "неинтересно",
            "впустую", "зря потратил", "потерял время",
    };

    /** Слова-отрицания, действующие в пределах окна. */
    private static final String[] NEGATIONS = {
            "не", "ни", "нет", "никогда", "ничего", "никак", "без",
    };

    /** Усилители — увеличивают вес маркера. */
    private static final String[] INTENSIFIERS = {
            "очень", "сильно", "жутко", "ужасно", "крайне", "совсем",
            "абсолютно", "безумно", "страшно", "реально", "так",
    };

    /** Классы когнитивных искажений с маркерами. */
    static final class Distortion {
        final String name;
        final String[] patterns;

        Distortion(String name, String[] patterns) {
            this.name = name;
            this.patterns = patterns;
        }
    }

    private static final Distortion[] DISTORTIONS = {
            new Distortion("Катастрофизация", new String[]{
                    "катастроф", "ужасн", "кошмар", "всё пропало", "все пропало",
                    "не пережив", "конец света", "хуже не бывает", "не справлюсь",
                    "провал", "крах", "развалил", "рухнул", "никогда не",
                    "трагеди", "беда", "караул"}),
            new Distortion("Сверхобобщение", new String[]{
                    "всегда", "никогда", "всё время", "постоянно", "всё так",
                    "все так", "никто", "все люди", "каждый раз", "опять",
                    "снова и снова", "только так", "любой раз"}),
            new Distortion("Чёрно-белое мышление", new String[]{
                    "всё или ничего", "или всё", "либо всё", "полный провал",
                    "идеальн", "совершенн", "непогрешим", "по-настоящему",
                    "настоящий", "никчёмн", "никчемн", "бесполезн",
                    "только идеально", "всё или"}),
            new Distortion("Чтение мыслей", new String[]{
                    "они думают", "он думает", "она думает", "она считает",
                    "он считает", "все думают", "все считают", "обо мне",
                    "меня осудят", "решат, что", "подумают, что", "смотрят на меня",
                    "смеются", "презирают", "считают меня", "наверняка думают"}),
            new Distortion("Долженствование", new String[]{
                    "я должен", "я должна", "должен был", "должна была",
                    "обязан", "обязана", "надо было", "следовало",
                    "не имею права", "положено", "нельзя", "стыдно",
                    "в моём возрасте", "так принято", "мужчина должен",
                    "женщина должна"}),
            new Distortion("Персонализация", new String[]{
                    "из-за меня", "из за меня", "моя вина", "я виноват",
                    "я виновата", "всё из-за", "все из-за", "это я",
                    "я причина", "моя ошибка", "я подвёл", "я подвел",
                    "я испортил", "я всё сломал"}),
            new Distortion("Навешивание ярлыков", new String[]{
                    "я неудачник", "я неудачница", "я ничтожество", "я глуп",
                    "я туп", "я лузер", "я слабак", "я никчём", "я никчем",
                    "я бесполез", "я безнадёж", "я безнадеж", "я трус",
                    "я ленив", "я бездар", "я урод", "я жалок"}),
            new Distortion("Предсказание будущего", new String[]{
                    "ничего не изменится", "так и будет", "не получится",
                    "провалю", "не сдам", "меня уволят", "не найд",
                    "никогда не будет", "бесполезно пытаться", "не стоит",
                    "всё равно", "все равно", "обречён", "обречен",
                    "не выйдет", "не справлюсь"}),
    };

    /** Темы-триггеры. */
    static final class Trigger {
        final String name;
        final String[] patterns;

        Trigger(String name, String[] patterns) {
            this.name = name;
            this.patterns = patterns;
        }
    }

    private static final Trigger[] TRIGGERS = {
            new Trigger("Работа / учёба", new String[]{
                    "работ", "учёб", "учеб", "дедлайн", "экзамен", "зачёт",
                    "зачет", "сесси", "начальник", "коллег", "универ", "диплом",
                    "вкр", "проект", "отчёт", "отчет", "задани", "собесед",
                    "офис", "смена", "клиент", "заказчик", "преподават", "защит",
                    "оценк", "контрольн", "лекци", "пар", "сдач", "сдал"}),
            new Trigger("Отношения / семья", new String[]{
                    "отношен", "партнёр", "партнер", "девушк", "парень",
                    "муж", "жена", "друг", "подруг", "ссор", "разрыв",
                    "семь", "родител", "мам", "пап", "мать", "отец",
                    "одиноч", "близк", "свидан", "расстал", "бывш",
                    "ребён", "ребен", "дет", "брат", "сестр", "бабушк", "дедушк"}),
            new Trigger("Сон", new String[]{
                    "сон", "сна", "бессон", "не сплю", "не спал", "не выспал",
                    "спать", "просыпа", "засыпа", "кошмар", "встал в",
                    "ночь", "ночи", "устав", "отдых", "высыпа"}),
            new Trigger("Финансы", new String[]{
                    "деньг", "финанс", "долг", "кредит", "зарплат", "оплат",
                    "плат", "дорого", "не хватает", "безработ", "ипотек",
                    "счёт", "счет", "голод", "продукт", "купил", "потрат"}),
            new Trigger("Здоровье", new String[]{
                    "здоровь", "болит", "усталость", "самочувств", "боле",
                    "заболе", "температур", "врач", "больниц", "анализ",
                    "лекарств", "таблет", "спорт", "зал", "трениров", "тело",
                    "голов", "живот", "спина", "давлени"}),
            new Trigger("Одиночество / изоляция", new String[]{
                    "одинок", "никому не нужен", "некому", "нет друзей",
                    "изоляц", "замкнут", "никто не звонит", "никто не пишет",
                    "сам по себе", "сама по себе", "далеко ото всех"}),
            new Trigger("Уверенность в себе", new String[]{
                    "самооценк", "неуверен", "стесня", "своё мнение", "свое мнение",
                    "боюсь сказать", "не могу отказать", "сравниваю себя",
                    "кажусь", "выгляжу", "внешност", "неловко", "стыдно",
                    "боюсь ошибит", "боюсь спрос"}),
    };

    // ---------------------------------------------------------------- //
    //  Результат
    // ---------------------------------------------------------------- //

    /** Расхождения не обнаружено (настроение не задано или совпадает с текстом). */
    public static final int DISCREPANCY_NONE = 0;
    /** Самооценка занижена относительно содержания записи. */
    public static final int DISCREPANCY_LOW = 1;
    /** Самооценка завышена: человек пишет о трудностях, но оценивает состояние высоко. */
    public static final int DISCREPANCY_HIGH = 2;

    public static final class Result {
        public String sentiment = "neutral";
        public float score;
        public final List<String> distortions = new ArrayList<>();
        public final List<String> triggers = new ArrayList<>();
        public int techniqueId;
        public String summary = "";

        /** Самооценка настроения 1..10; 0 — не указана. */
        public int mood;
        /** Код расхождения между текстом и самооценкой. */
        public int discrepancy = DISCREPANCY_NONE;

        /** Конкретные найденные слова — для объяснения решения. */
        public final List<String> matchedPositive = new ArrayList<>();
        public final List<String> matchedNegative = new ArrayList<>();
    }

    // ---------------------------------------------------------------- //
    //  Дерево решений
    // ---------------------------------------------------------------- //

    public static Result analyze(String text) {
        return analyze(text, 0);
    }

    /**
     * Основной метод анализа.
     *
     * @param text текст записи
     * @param mood самооценка настроения 1..10; 0 — пользователь не указывал.
     *             Настроение не заменяет анализ текста, а дополняет его:
     *             сравнивается словесный фон и самоотчёт.
     */
    public static Result analyze(String text, int mood) {
        Result r = new Result();
        String low = text == null ? "" : text.toLowerCase(Locale.ROOT);
        String[] words = low.split("[^а-яёa-z]+");

        // --- Шаг 1: тональность ---
        float pos = 0f;
        float neg = 0f;

        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.isEmpty()) continue;

            boolean negated = isNegated(words, i);
            float weight = isIntensified(words, i) ? 1.5f : 1f;

            String posHit = matchDictionary(w, POSITIVE);
            String negHit = matchDictionary(w, NEGATIVE);

            if (posHit != null) {
                if (negated) {
                    neg += weight;               // «не рад» — негатив
                } else {
                    pos += weight;
                    r.matchedPositive.add(posHit);
                }
            }
            if (negHit != null) {
                if (negated) {
                    pos += weight * 0.5f;        // «не страшно» — слабый позитив
                } else {
                    neg += weight;
                    r.matchedNegative.add(negHit);
                }
            }
        }

        // Фразовые маркеры, которые не ловятся по отдельным словам
        for (String phrase : NEGATIVE) {
            if (phrase.contains(" ") && low.contains(phrase)) {
                neg += 1f;
                r.matchedNegative.add(phrase);
            }
        }

        if (pos == 0 && neg == 0) {
            r.sentiment = "neutral";
            r.score = 0f;
        } else {
            float score = (pos - neg) / (pos + neg);
            score = Math.max(-1f, Math.min(1f, score));
            r.score = score;
            if (score > 0.15f) {
                r.sentiment = "positive";
            } else if (score < -0.15f) {
                r.sentiment = "negative";
            } else {
                // Слабый перевес: если одна сторона заметно сильнее другой,
                // не размываем сигнал до нейтрального.
                float total = pos + neg;
                float diff = Math.abs(pos - neg);
                if (total >= 2 && diff / total >= 0.4f) {
                    r.sentiment = pos > neg ? "positive" : "negative";
                } else {
                    r.sentiment = "neutral";
                }
            }
        }

        // --- Шаг 2: сопоставление с самооценкой настроения ---
        r.mood = mood;
        r.discrepancy = evaluateDiscrepancy(r.sentiment, mood);
        if (r.discrepancy != DISCREPANCY_NONE) {
            r.score = (r.score + moodNormalized(mood)) / 2f;
        }

        // --- Шаг 3: когнитивные искажения ---
        for (Distortion d : DISTORTIONS) {
            if (countHits(low, d.patterns) > 0) {
                r.distortions.add(d.name);
            }
        }

        // --- Шаг 4: триггеры ---
        for (Trigger t : TRIGGERS) {
            if (countHits(low, t.patterns) > 0) {
                r.triggers.add(t.name);
            }
        }

        // --- Шаг 5: подбор техники ---
        r.techniqueId = pickTechnique(r.distortions, r.triggers);

        // Позитивной записи без искажений техника не нужна
        if ("positive".equals(r.sentiment) && r.distortions.isEmpty()) {
            r.techniqueId = 0;
        }

        // --- Шаг 6: текстовая интерпретация ---
        r.summary = buildSummary(r);
        return r;
    }

    // ---------------------------------------------------------------- //
    //  Вспомогательные методы
    // ---------------------------------------------------------------- //

    /** Проверяет, есть ли отрицание в пределах 2 слов перед маркером. */
    private static boolean isNegated(String[] words, int index) {
        int from = Math.max(0, index - 2);
        for (int i = from; i < index; i++) {
            if (words[i].isEmpty()) continue;
            for (String n : NEGATIONS) {
                if (words[i].equals(n)) return true;
            }
        }
        return false;
    }

    /** Проверяет усилитель в пределах 2 слов перед маркером. */
    private static boolean isIntensified(String[] words, int index) {
        int from = Math.max(0, index - 2);
        for (int i = from; i < index; i++) {
            if (words[i].isEmpty()) continue;
            for (String n : INTENSIFIERS) {
                if (words[i].equals(n)) return true;
            }
        }
        return false;
    }

    /**
     * Ищет совпадение слова со словарём.
     *
     * Маркер — стем: срабатывает, если слово начинается на него.
     * Дополнительно отсекаем очень короткие слова, чтобы не было
     * ложных срабатываний («сон» внутри «сонный» — это нормально,
     * а «нет» внутри «нетерпение» — уже нет).
     */
    private static String matchDictionary(String word, String[] dictionary) {
        for (String stem : dictionary) {
            if (stem.contains(" ")) continue;   // фразы обрабатываются отдельно
            if (word.startsWith(stem)) {
                // защита от слишком коротких стемов в длинных словах
                if (stem.length() <= 3 && word.length() > stem.length() + 5) {
                    continue;
                }
                return stem;
            }
        }
        return null;
    }

    /** Считает попадания по подстрокам (для фраз и искажений). */
    private static int countHits(String text, String[] patterns) {
        int n = 0;
        for (String p : patterns) {
            if (text.contains(p)) n++;
        }
        return n;
    }

    /**
     * Приводит настроение 1..10 к шкале −1..+1.
     * 5.5 — нейтральная середина.
     */
    static float moodNormalized(int mood) {
        if (mood <= 0) return 0f;
        return (mood - 5.5f) / 4.5f;
    }

    /**
     * Сравнивает словесный фон и самооценку.
     *
     * Дерево решений:
     *   настроение не задано                           → расхождения нет
     *   низкая оценка (1..3) при нейтральном/позитивном тексте → LOW
     *   высокая оценка (8..10) при негативном тексте          → HIGH
     *   остальное                                      → нет
     */
    static int evaluateDiscrepancy(String sentiment, int mood) {
        if (mood <= 0) return DISCREPANCY_NONE;

        boolean lowMood = mood <= 3;
        boolean highMood = mood >= 8;

        if (lowMood && !"negative".equals(sentiment)) {
            return DISCREPANCY_LOW;
        }
        if (highMood && "negative".equals(sentiment)) {
            return DISCREPANCY_HIGH;
        }
        return DISCREPANCY_NONE;
    }

    /** Выбор техники: сначала по найденному искажению, затем по триггеру. */
    private static int pickTechnique(List<String> distortions, List<String> triggers) {
        ru.vkr.selfhelp.model.Technique[] all = ru.vkr.selfhelp.data.Seeds.TECHNIQUES;

        // приоритет — искажения
        for (String d : distortions) {
            for (ru.vkr.selfhelp.model.Technique t : all) {
                for (String target : t.targets) {
                    if (target.equalsIgnoreCase(d)) {
                        return t.id;
                    }
                }
            }
        }

        // затем — триггеры
        for (String tr : triggers) {
            for (ru.vkr.selfhelp.model.Technique t : all) {
                for (String target : t.targets) {
                    if (target.equalsIgnoreCase(tr)) {
                        return t.id;
                    }
                }
            }
        }
        return 0;
    }

    private static String buildSummary(Result r) {
        StringBuilder sb = new StringBuilder();
        switch (r.sentiment) {
            case "positive":
                sb.append("Преобладает позитивный эмоциональный фон");
                break;
            case "negative":
                sb.append("Преобладает негативный эмоциональный фон");
                break;
            default:
                sb.append("Эмоциональный фон нейтральный");
        }

        if (!r.distortions.isEmpty()) {
            sb.append("; обнаружены возможные искажения: ");
            sb.append(joinList(r.distortions));
        }
        if (!r.triggers.isEmpty()) {
            sb.append("; вероятные триггеры: ");
            sb.append(joinList(r.triggers));
        }

        // Расхождение между самооценкой и содержанием записи
        if (r.discrepancy == DISCREPANCY_HIGH) {
            sb.append("; вы оценили настроение высоко (").append(r.mood)
                    .append("/10), но в тексте много негативных признаков — ")
                    .append("стоит присмотреться, что именно давит");
        } else if (r.discrepancy == DISCREPANCY_LOW) {
            sb.append("; вы оценили настроение низко (").append(r.mood)
                    .append("/10), хотя в записи мало негативных признаков — ")
                    .append("возможно, дело в общем самочувствии, а не в описанной ситуации");
        }

        if (r.techniqueId > 0) {
            ru.vkr.selfhelp.model.Technique t =
                    ru.vkr.selfhelp.data.Seeds.byId(r.techniqueId);
            if (t != null) {
                sb.append("; рекомендуется техника «").append(t.title).append("»");
            }
        }
        sb.append('.');
        return sb.toString();
    }

    /** Склейка списка через запятую в нижнем регистре (совместимо с любым API). */
    private static String joinList(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }
}
