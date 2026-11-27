package ru.vkr.selfhelp.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.analysis.Scales;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.model.DiaryEntry;
import ru.vkr.selfhelp.model.TestResult;

/** Динамика настроения и результатов опросников. */
public class ProgressActivity extends AppCompatActivity {

    private Database db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_progress);

        db = Database.get(this);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // Опросники проходятся отсюда — это удобное место, где видна динамика
        findViewById(R.id.btn_take_test).setOnClickListener(v ->
                startActivity(new android.content.Intent(this, TestActivity.class)));

        buildMoodChart();
        buildTestsChart();
        buildSummary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // После прохождения опросников обновляем графики
        buildMoodChart();
        buildTestsChart();
        buildSummary();
        updateAssessmentHint();
    }

    /** Подпись под кнопкой: когда проходились в последний раз. */
    private void updateAssessmentHint() {
        TextView hint = findViewById(R.id.assessment_hint);
        TestResult gad = db.getLastTest("gad7");
        TestResult phq = db.getLastTest("phq9");

        if (gad == null && phq == null) {
            hint.setText("GAD-7 и PHQ-9 проходятся вместе, за один раз. "
                    + "Можно проходить повторно в любой момент.");
        } else {
            String when = gad != null ? gad.createdAt : phq.createdAt;
            hint.setText("Последнее прохождение: " + when
                    + ". Можно пройти повторно, чтобы отследить изменения.");
        }
    }

    private void buildMoodChart() {
        LineChartView chart = findViewById(R.id.chart_mood);
        TextView empty = findViewById(R.id.mood_empty);

        List<DiaryEntry> entries = db.getEntriesAsc();

        LineChartView.Series s = new LineChartView.Series(
                Color.parseColor("#5F7A58"), "Настроение");
        for (DiaryEntry e : entries) {
            if (e.mood > 0) s.values.add((float) e.mood);
        }

        if (s.values.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);

        List<LineChartView.Series> list = new ArrayList<>();
        list.add(s);
        chart.setRange(1f, 10f);
        chart.setSeries(list);
    }

    private void buildTestsChart() {
        LineChartView chart = findViewById(R.id.chart_tests);
        TextView empty = findViewById(R.id.tests_empty);

        List<TestResult> tests = db.getTests();

        LineChartView.Series gad = new LineChartView.Series(
                Color.parseColor("#5F7A58"), "GAD-7");
        LineChartView.Series phq = new LineChartView.Series(
                Color.parseColor("#B2543E"), "PHQ-9");

        for (TestResult t : tests) {
            if ("gad7".equals(t.scale)) {
                gad.values.add((float) t.score);
            } else {
                phq.values.add((float) t.score);
            }
        }

        if (gad.values.isEmpty() && phq.values.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);

        List<LineChartView.Series> list = new ArrayList<>();
        if (!gad.values.isEmpty()) list.add(gad);
        if (!phq.values.isEmpty()) list.add(phq);
        chart.setRange(0f, 27f);
        chart.setSeries(list);
    }

    private void buildSummary() {
        TextView summary = findViewById(R.id.summary_text);

        List<DiaryEntry> entries = db.getEntriesAsc();
        if (entries.isEmpty()) {
            summary.setText("Записей пока нет. Заполните дневник, чтобы увидеть сводку.");
            return;
        }

        int positive = 0, negative = 0, neutral = 0;
        Map<String, Integer> distortions = new HashMap<>();
        Map<String, Integer> triggers = new HashMap<>();

        for (DiaryEntry e : entries) {
            switch (e.sentiment) {
                case "positive":
                    positive++;
                    break;
                case "negative":
                    negative++;
                    break;
                default:
                    neutral++;
            }
            for (String d : e.distortions) {
                distortions.put(d, distortions.containsKey(d) ? distortions.get(d) + 1 : 1);
            }
            for (String t : e.triggers) {
                triggers.put(t, triggers.containsKey(t) ? triggers.get(t) + 1 : 1);
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Записей: ").append(entries.size()).append('\n');
        sb.append("Тональность — позитивных: ").append(positive)
                .append(", негативных: ").append(negative)
                .append(", нейтральных: ").append(neutral).append('\n');

        if (!distortions.isEmpty()) {
            sb.append("\nЧастые искажения:\n");
            for (Map.Entry<String, Integer> en : topEntries(distortions)) {
                sb.append("· ").append(en.getKey()).append(" — ").append(en.getValue()).append('\n');
            }
        }
        if (!triggers.isEmpty()) {
            sb.append("\nЧастые триггеры:\n");
            for (Map.Entry<String, Integer> en : topEntries(triggers)) {
                sb.append("· ").append(en.getKey()).append(" — ").append(en.getValue()).append('\n');
            }
        }

        TestResult gad = db.getLastTest("gad7");
        TestResult phq = db.getLastTest("phq9");
        if (gad != null || phq != null) {
            sb.append("\nПоследние результаты:\n");
            if (gad != null) {
                sb.append("GAD-7: ").append(Scales.format("gad7", gad.score)).append('\n');
            }
            if (phq != null) {
                sb.append("PHQ-9: ").append(Scales.format("phq9", phq.score)).append('\n');
            }
        }

        summary.setText(sb.toString().trim());
    }

    private List<Map.Entry<String, Integer>> topEntries(Map<String, Integer> map) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(map.entrySet());
        list.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        return list.size() > 5 ? list.subList(0, 5) : list;
    }
}
