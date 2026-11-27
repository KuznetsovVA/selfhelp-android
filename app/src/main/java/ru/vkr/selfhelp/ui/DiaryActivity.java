package ru.vkr.selfhelp.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.analysis.AnalyzerFactory;
import ru.vkr.selfhelp.analysis.CrisisDetector;
import ru.vkr.selfhelp.analysis.DecisionTreeAnalyzer;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.data.Seeds;
import ru.vkr.selfhelp.model.DiaryEntry;
import ru.vkr.selfhelp.model.Technique;
import ru.vkr.selfhelp.util.Text;
import ru.vkr.selfhelp.util.Ui;

/** Дневник: ввод записи, анализ и история. */
public class DiaryActivity extends AppCompatActivity {

    private Database db;
    private EditText entryText;
    private SeekBar moodSeek;
    private TextView moodLabel;
    private LinearLayout entriesContainer;
    private TextView emptyHint;
    private LinearLayout cardResult;
    private TextView resultSummary;
    private TextView resultChips;
    private Button btnShowTechnique;

    private int lastTechniqueId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_diary);

        db = Database.get(this);

        entryText = findViewById(R.id.entry_text);
        moodSeek = findViewById(R.id.mood_seek);
        moodLabel = findViewById(R.id.mood_label);
        entriesContainer = findViewById(R.id.entries_container);
        emptyHint = findViewById(R.id.empty_hint);
        cardResult = findViewById(R.id.card_result);
        resultSummary = findViewById(R.id.result_summary);
        resultChips = findViewById(R.id.result_chips);
        btnShowTechnique = findViewById(R.id.btn_show_technique);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        moodSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                moodLabel.setText("Настроение: " + (progress + 1) + " / 10");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        findViewById(R.id.btn_save).setOnClickListener(v -> saveEntry());
        btnShowTechnique.setOnClickListener(v -> showTechnique(lastTechniqueId));

        loadEntries();
    }

    private void saveEntry() {
        String text = entryText.getText().toString().trim();
        if (text.isEmpty()) {
            Ui.toast(this, "Запись не может быть пустой");
            return;
        }

        // Кризисные признаки проверяются всегда и имеют приоритет
        if (CrisisDetector.detect(text)) {
            showCrisisDialog();
            return;
        }

        boolean[] fallback = {false};
        int mood = moodSeek.getProgress() + 1;

        // Настроение передаётся в анализ: сравнивается с содержанием записи
        DecisionTreeAnalyzer.Result r;
        if (AnalyzerFactory.isServerMode(db)) {
            // Серверный анализ не знает о локальном ползунке — считаем локально
            r = DecisionTreeAnalyzer.analyze(text, mood);
        } else {
            r = AnalyzerFactory.analyzeWithFallback(db, text, mood, fallback);
        }

        DiaryEntry e = new DiaryEntry(text, mood, Database.now());
        e.sentiment = r.sentiment;
        e.sentimentScore = r.score;
        e.distortions = r.distortions;
        e.triggers = r.triggers;
        e.techniqueId = r.techniqueId;
        e.summary = r.summary;

        db.insertEntry(e);

        entryText.setText("");
        showResult(r);
        loadEntries();

        String msg = fallback[0]
                ? "Сервер недоступен — проанализировано на устройстве"
                : "Запись сохранена и проанализирована";
        Ui.toast(this, msg);
    }

    private void showResult(DecisionTreeAnalyzer.Result r) {
        cardResult.setVisibility(View.VISIBLE);
        resultSummary.setText(r.summary);

        StringBuilder chips = new StringBuilder();
        chips.append("Тональность: ").append(toneLabel(r.sentiment));
        if (!r.distortions.isEmpty()) {
            chips.append(" · Искажения: ").append(Text.join(r.distortions));
        }
        if (!r.triggers.isEmpty()) {
            chips.append(" · Триггеры: ").append(Text.join(r.triggers));
        }
        resultChips.setText(chips.toString());

        lastTechniqueId = r.techniqueId;
        btnShowTechnique.setVisibility(r.techniqueId > 0 ? View.VISIBLE : View.GONE);
    }

    private String toneLabel(String sentiment) {
        switch (sentiment) {
            case "positive":
                return "позитивная";
            case "negative":
                return "негативная";
            default:
                return "нейтральная";
        }
    }

    private void loadEntries() {
        List<DiaryEntry> entries = db.getEntries();
        entriesContainer.removeAllViews();
        emptyHint.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (DiaryEntry e : entries) {
            View item = inflater.inflate(R.layout.item_entry, entriesContainer, false);

            ((TextView) item.findViewById(R.id.item_meta))
                    .setText(e.createdAt + " · настроение " + e.mood + "/10");

            ((TextView) item.findViewById(R.id.item_text)).setText(e.text);

            StringBuilder chips = new StringBuilder("Тональность: ");
            chips.append(toneLabel(e.sentiment));
            if (!e.distortions.isEmpty()) {
                chips.append(" · ").append(Text.join(e.distortions));
            }
            if (!e.triggers.isEmpty()) {
                chips.append(" · Триггеры: ").append(Text.join(e.triggers));
            }
            ((TextView) item.findViewById(R.id.item_chips)).setText(chips.toString());
            ((TextView) item.findViewById(R.id.item_summary)).setText(e.summary);

            final int techId = e.techniqueId;
            if (techId > 0) {
                View chipsView = item.findViewById(R.id.item_chips);
                chipsView.setOnClickListener(v -> showTechnique(techId));
            }

            entriesContainer.addView(item);
        }
    }

    private void showTechnique(int id) {
        Technique t = Seeds.byId(id);
        if (t == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append(t.description).append("\n\n");
        for (int i = 0; i < t.steps.length; i++) {
            sb.append(i + 1).append(". ").append(t.steps[i]).append('\n');
        }
        sb.append("\nВремя: ~").append(t.durationMin).append(" мин");

        new AlertDialog.Builder(this)
                .setTitle(t.title)
                .setMessage(sb.toString())
                .setPositiveButton("Понятно", null)
                .show();
    }

    private void showCrisisDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Нужна поддержка")
                .setMessage("В записи есть признаки, которые требуют внимания специалиста.\n\n"
                        + "Пожалуйста, обратитесь за помощью. Экстренные контакты — в разделе «Нужна помощь».")
                .setPositiveButton("Показать контакты", (d, w) ->
                        startActivity(new Intent(this, CrisisActivity.class)))
                .setNegativeButton("Закрыть", null)
                .show();
    }
}
