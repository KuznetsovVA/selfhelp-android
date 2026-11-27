package ru.vkr.selfhelp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.analysis.AnalyzerFactory;
import ru.vkr.selfhelp.analysis.Scales;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.model.TestResult;

/** Главный экран: сводка и переходы в разделы. */
public class MainActivity extends AppCompatActivity {

    private Database db;
    private TextView userEmail;
    private TextView stats;
    private TextView lastTests;
    private TextView sourceHint;
    private Switch switchServer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = Database.get(this);

        userEmail = findViewById(R.id.user_email);
        stats = findViewById(R.id.stats);
        lastTests = findViewById(R.id.last_tests);
        sourceHint = findViewById(R.id.source_hint);
        switchServer = findViewById(R.id.switch_server);

        findViewById(R.id.btn_open_diary).setOnClickListener(v ->
                startActivity(new Intent(this, DiaryActivity.class)));

        findViewById(R.id.btn_open_tests).setOnClickListener(v ->
                startActivity(new Intent(this, TestActivity.class)));

        findViewById(R.id.btn_open_techniques).setOnClickListener(v ->
                startActivity(new Intent(this, TechniquesActivity.class)));

        findViewById(R.id.btn_open_progress).setOnClickListener(v ->
                startActivity(new Intent(this, ProgressActivity.class)));

        findViewById(R.id.btn_open_psychologists).setOnClickListener(v ->
                startActivity(new Intent(this, PsychologistsActivity.class)));

        findViewById(R.id.btn_crisis).setOnClickListener(v ->
                startActivity(new Intent(this, CrisisActivity.class)));

        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            ru.vkr.selfhelp.util.Ui.logout(this);
            startActivity(new Intent(this, AuthActivity.class));
            finish();
        });

        // Переключатель источника анализа
        if (switchServer != null) {
            switchServer.setOnCheckedChangeListener((buttonView, isChecked) -> {
                AnalyzerFactory.setServerMode(db, isChecked);
                updateSourceHint();
                if (isChecked) {
                    ru.vkr.selfhelp.util.Ui.toast(this,
                            "Серверный анализ включён. При недоступности сервера используется локальный.");
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        userEmail.setText(ru.vkr.selfhelp.util.Ui.currentUser(this));

        int entries = db.countEntries();
        int requests = db.countRequests();
        stats.setText("Записей: " + entries + " · Заявок специалисту: " + requests);

        TestResult gad = db.getLastTest("gad7");
        TestResult phq = db.getLastTest("phq9");

        StringBuilder sb = new StringBuilder();
        boolean showReminder = false;

        if (gad == null && phq == null) {
            // Если опросники отложены — напоминаем, но не навязываем
            String skippedAt = db.getSetting("tests_skipped", "");
            if (skippedAt != null && !skippedAt.isEmpty()) {
                sb.append("Опросники отложены. Пройдите их, когда будет удобно.")
                        .append(" Раздел «Динамика».");
                showReminder = true;
            }
        } else {
            if (gad != null) {
                sb.append("GAD-7: ").append(Scales.format("gad7", gad.score));
            }
            if (phq != null) {
                if (sb.length() > 0) sb.append("\n");
                sb.append("PHQ-9: ").append(Scales.format("phq9", phq.score));
            }
            // После прохождения опросников напоминание снимается
            String skippedAt = db.getSetting("tests_skipped", "");
            if (skippedAt != null && !skippedAt.isEmpty()) {
                db.setSetting("tests_skipped", "");
            }
        }

        // Карточка показывается только если есть отложенный опрос
        findViewById(R.id.card_tests_reminder)
                .setVisibility(showReminder ? View.VISIBLE : View.GONE);

        lastTests.setText(sb.toString());

        if (switchServer != null) {
            switchServer.setChecked(AnalyzerFactory.isServerMode(db));
            updateSourceHint();
        }
    }

    private void updateSourceHint() {
        if (switchServer == null || sourceHint == null) return;
        boolean server = switchServer.isChecked();
        sourceHint.setText(server ? R.string.source_server_desc : R.string.source_local_desc);
    }
}
