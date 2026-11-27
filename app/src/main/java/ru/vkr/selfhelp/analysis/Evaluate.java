package ru.vkr.selfhelp.analysis;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Прогоняет датасет через анализатор и считает метрики качества.
 *
 * Запуск:
 *   java -cp <classes> ru.vkr.selfhelp.analysis.Evaluate --dataset docs/dataset.json
 */
public final class Evaluate {

    public static void main(String[] args) throws Exception {
        String datasetPath = "docs/dataset.json";
        for (int i = 0; i < args.length - 1; i++) {
            if ("--dataset".equals(args[i])) {
                datasetPath = args[i + 1];
            }
        }

        File f = new File(datasetPath);
        if (!f.exists()) {
            System.err.println("Файл не найден: " + f.getAbsolutePath());
            System.exit(1);
        }

        String json = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);

        // Простой разбор JSON без внешних библиотек
        List<Map<String, String>> records = parseRecords(json);

        int total = records.size();
        int tonalityCorrect = 0;

        Map<String, Integer> tpMap = new LinkedHashMap<>();
        Map<String, Integer> fpMap = new LinkedHashMap<>();
        Map<String, Integer> fnMap = new LinkedHashMap<>();

        System.out.println("╔══════════════════════════════════════════════════════════════════╗");
        System.out.println("║  ОЦЕНКА КАЧЕСТВА АНАЛИЗАТОРА                                     ║");
        System.out.println("╚══════════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("Записей в датасете: " + total);
        System.out.println();

        int idx = 0;
        for (Map<String, String> rec : records) {
            idx++;
            String text = rec.get("text");
            String expectedTone = rec.get("tonality");
            String expectedDist = rec.get("distortions");

            DecisionTreeAnalyzer.Result r = DecisionTreeAnalyzer.analyze(text, 5);

            boolean toneOk = expectedTone.equals(r.sentiment);
            if (toneOk) tonalityCorrect++;

            // искажения
            List<String> expected = splitCsv(expectedDist);
            List<String> actual = r.distortions;

            for (String e : expected) {
                if (actual.contains(e)) {
                    tpMap.merge(e, 1, Integer::sum);
                } else {
                    fnMap.merge(e, 1, Integer::sum);
                }
            }
            for (String a : actual) {
                if (!expected.contains(a)) {
                    fpMap.merge(a, 1, Integer::sum);
                }
            }

            System.out.printf("%2d. %-9s %-9s %s%n", idx, expectedTone, r.sentiment,
                    toneOk ? "OK" : "ОШИБКА");
            if (!toneOk) {
                System.out.println("     Текст: " + text);
            }
        }

        double accuracy = (double) tonalityCorrect / total * 100;

        System.out.println();
        System.out.println("══════════════════════════════════════════════════════════════════");
        System.out.println("  ТОНАЛЬНОСТЬ");
        System.out.println("══════════════════════════════════════════════════════════════════");
        System.out.printf("  Верно: %d из %d%n", tonalityCorrect, total);
        System.out.printf("  Accuracy: %.1f%%%n", accuracy);

        System.out.println();
        System.out.println("══════════════════════════════════════════════════════════════════");
        System.out.println("  КОГНИТИВНЫЕ ИСКАЖЕНИЯ (по классам)");
        System.out.println("══════════════════════════════════════════════════════════════════");
        System.out.printf("  %-28s %4s %4s %4s %7s %7s%n",
                "Класс", "TP", "FP", "FN", "Prec", "Recall");

        List<String> allClasses = new ArrayList<>();
        allClasses.addAll(tpMap.keySet());
        for (String k : fpMap.keySet()) {
            if (!allClasses.contains(k)) allClasses.add(k);
        }
        for (String k : fnMap.keySet()) {
            if (!allClasses.contains(k)) allClasses.add(k);
        }
        java.util.Collections.sort(allClasses);

        double sumPrec = 0, sumRecall = 0;
        int countWithSupport = 0;

        for (String cls : allClasses) {
            int tp = tpMap.getOrDefault(cls, 0);
            int fp = fpMap.getOrDefault(cls, 0);
            int fn = fnMap.getOrDefault(cls, 0);

            double prec = (tp + fp) > 0 ? (double) tp / (tp + fp) : 0;
            double rec = (tp + fn) > 0 ? (double) tp / (tp + fn) : 0;

            System.out.printf("  %-28s %4d %4d %4d %6.0f%% %6.0f%%%n",
                    cls, tp, fp, fn, prec * 100, rec * 100);

            if (tp + fn > 0) {
                sumPrec += prec;
                sumRecall += rec;
                countWithSupport++;
            }
        }

        if (countWithSupport > 0) {
            System.out.println();
            System.out.printf("  Macro Precision: %.1f%%%n", sumPrec / countWithSupport * 100);
            System.out.printf("  Macro Recall:    %.1f%%%n", sumRecall / countWithSupport * 100);
        }
    }

    /** Минимальный разбор: извлекает поля записи. */
    private static List<Map<String, String>> parseRecords(String json) {
        List<Map<String, String>> list = new ArrayList<>();
        Pattern recPat = Pattern.compile("\\{\\s*\"text\"\\s*:\\s*\"([^\"]*)\",\\s*"
                + "\"tonality\"\\s*:\\s*\"([^\"]*)\",\\s*"
                + "\"distortions\"\\s*:\\s*\\[([^\\]]*)\\],\\s*"
                + "\"triggers\"\\s*:\\s*\\[([^\\]]*)\\]\\s*\\}", Pattern.DOTALL);

        Matcher m = recPat.matcher(json);
        while (m.find()) {
            Map<String, String> rec = new LinkedHashMap<>();
            rec.put("text", m.group(1).replace("\\\"", "\""));
            rec.put("tonality", m.group(2));
            rec.put("distortions", m.group(3));
            rec.put("triggers", m.group(4));
            list.add(rec);
        }
        return list;
    }

    private static List<String> splitCsv(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String part : raw.split(",")) {
            String s = part.trim().replace("\"", "");
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }
}
