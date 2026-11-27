package ru.vkr.selfhelp.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.analysis.Scales;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.model.TestResult;
import ru.vkr.selfhelp.util.Ui;

/**
 * Самооценка состояния: GAD-7 и PHQ-9 в одной форме.
 *
 * Опросники проходятся вместе — это связка, а не два отдельных раздела.
 * Ответы хранятся в разреженных массивах, заполняемых по радио-кнопкам,
 * поэтому проверка «всё ли отвечено» работает независимо от порядка ввода.
 */
public class TestActivity extends AppCompatActivity {

    /** Флаг первого запуска: форма предлагается сразу после регистрации. */
    public static final String EXTRA_FIRST_RUN = "first_run";

    private Database db;
    private boolean firstRun;

    /** Выбранные варианты (0..3) по каждому вопросу; -1 = не отвечено. */
    private final int[] gadAnswers = filled(-1, 7);
    private final int[] phqAnswers = filled(-1, 9);

    private LinearLayout questionsContainer;
    private LinearLayout cardResult;
    private TextView resultScore;
    private TextView resultLevel;
    private TextView testInstruction;
    private Button btnToCrisis;
    private Button btnSecondScale;
    private Button btnCalculate;

    private boolean phqIncluded = false;

    private static int[] filled(int value, int size) {
        int[] a = new int[size];
        java.util.Arrays.fill(a, value);
        return a;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_test);

        db = Database.get(this);
        firstRun = getIntent().getBooleanExtra(EXTRA_FIRST_RUN, false);

        questionsContainer = findViewById(R.id.questions_container);
        cardResult = findViewById(R.id.card_result);
        resultScore = findViewById(R.id.result_score);
        resultLevel = findViewById(R.id.result_level);
        testInstruction = findViewById(R.id.test_instruction);
        btnToCrisis = findViewById(R.id.btn_to_crisis);
        btnSecondScale = findViewById(R.id.btn_second_scale);
        btnCalculate = findViewById(R.id.btn_calculate);

        findViewById(R.id.btn_back).setOnClickListener(v -> {
            if (firstRun) {
                goToMain();
            } else {
                finish();
            }
        });

        btnCalculate.setOnClickListener(v -> calculate());
        btnToCrisis.setOnClickListener(v ->
                startActivity(new Intent(this, CrisisActivity.class)));

        btnSecondScale.setOnClickListener(v -> {
            phqIncluded = true;
            btnSecondScale.setVisibility(View.GONE);
            buildForm();
        });

        // При первом запуске второй опросник подключается сразу —
        // человек проходит связку целиком.
        if (firstRun) {
            phqIncluded = true;
            testInstruction.setText("Заполните оба опросника подряд. Это помогает точнее "
                    + "оценить состояние. " + Scales.INSTRUCTION);
        }

        buildForm();

        Button btnSkip = findViewById(R.id.btn_skip);
        if (firstRun) {
            btnSkip.setVisibility(View.VISIBLE);
            btnSkip.setOnClickListener(v -> confirmSkip());
        }

        // Если PHQ-9 ещё не подключён — предлагаем добавить
        btnSecondScale.setVisibility(phqIncluded ? View.GONE : View.VISIBLE);
    }

    /** Перестраивает форму: GAD-7 и, если подключён, PHQ-9. */
    private void buildForm() {
        questionsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        addScaleBlock(inflater, "gad7", "GAD-7 · тревога", Scales.GAD7_QUESTIONS, gadAnswers);

        if (phqIncluded) {
            addScaleBlock(inflater, "phq9", "PHQ-9 · депрессия", Scales.PHQ9_QUESTIONS, phqAnswers);
        }

        cardResult.setVisibility(View.GONE);
    }

    private void addScaleBlock(LayoutInflater inflater, String scaleKey, String heading,
                               String[] questions, int[] store) {
        // Заголовок блока
        TextView header = new TextView(this);
        header.setText(heading);
        header.setTextSize(16f);
        header.setTextColor(getColor(R.color.primary_dark));
        header.setPadding(0, 16, 0, 4);
        header.setTypeface(null, android.graphics.Typeface.BOLD);
        questionsContainer.addView(header);

        // Разделитель
        View divider = new View(this);
        divider.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 2));
        divider.setBackgroundColor(getColor(R.color.border));
        questionsContainer.addView(divider);

        for (int i = 0; i < questions.length; i++) {
            View item = inflater.inflate(R.layout.item_question, questionsContainer, false);
            TextView q = item.findViewById(R.id.question_text);
            q.setText((i + 1) + ". " + questions[i]);

            RadioGroup group = item.findViewById(R.id.options_group);

            for (int opt = 0; opt < Scales.OPTIONS.length; opt++) {
                RadioButton rb = new RadioButton(this);
                rb.setId(View.generateViewId());
                rb.setText(Scales.OPTIONS[opt]);
                rb.setTextSize(14f);
                rb.setPadding(0, 12, 0, 12);
                rb.setTag(opt);
                group.addView(rb);

                // Восстанавливаем ранее выбранный ответ при перестройке формы
                if (store[i] == opt) {
                    group.check(rb.getId());
                }
            }

            final int index = i;
            final int[] target = store;

            group.setOnCheckedChangeListener((g, checkedId) -> {
                RadioButton rb = g.findViewById(checkedId);
                if (rb != null && rb.getTag() instanceof Integer) {
                    target[index] = (Integer) rb.getTag();
                }
            });

            questionsContainer.addView(item);
        }
    }

    /** Считает результаты по всем заполненным опросникам. */
    private void calculate() {
        // Проверяем GAD-7
        for (int i = 0; i < gadAnswers.length; i++) {
            if (gadAnswers[i] < 0) {
                Ui.toast(this, "GAD-7: ответьте на вопрос " + (i + 1));
                return;
            }
        }

        // Проверяем PHQ-9, если он включён
        if (phqIncluded) {
            for (int i = 0; i < phqAnswers.length; i++) {
                if (phqAnswers[i] < 0) {
                    Ui.toast(this, "PHQ-9: ответьте на вопрос " + (i + 1));
                    return;
                }
            }
        }

        List<String> summary = new ArrayList<>();
        boolean anyCrisis = false;

        // GAD-7
        int gadScore = Scales.sum(gadAnswers);
        String gadLevel = Scales.interpret("gad7", gadScore);
        boolean gadCrisis = Scales.isCrisis("gad7", gadAnswers, gadScore);
        db.insertTest(new TestResult("gad7", gadAnswers.clone(), gadScore, gadLevel, gadCrisis, Database.now()));
        summary.add("GAD-7: " + gadScore + " — " + gadLevel);
        anyCrisis |= gadCrisis;

        // PHQ-9
        if (phqIncluded) {
            int phqScore = Scales.sum(phqAnswers);
            String phqLevel = Scales.interpret("phq9", phqScore);
            boolean phqCrisis = Scales.isCrisis("phq9", phqAnswers, phqScore);
            db.insertTest(new TestResult("phq9", phqAnswers.clone(), phqScore, phqLevel, phqCrisis, Database.now()));
            summary.add("PHQ-9: " + phqScore + " — " + phqLevel);
            anyCrisis |= phqCrisis;
        }

        // Снимаем напоминание о пропуске, если оно было
        db.setSetting("tests_skipped", "");

        showResult(summary, anyCrisis);
    }

    private void showResult(List<String> lines, boolean crisis) {
        cardResult.setVisibility(View.VISIBLE);

        resultScore.setText("Результат");
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line).append('\n');
        }

        if (crisis) {
            sb.append("\nОбнаружены признаки, требующие внимания специалиста. ")
                    .append("Самопомощь приостановлена.");
            btnToCrisis.setVisibility(View.VISIBLE);
        } else {
            btnToCrisis.setVisibility(View.GONE);
        }

        resultLevel.setText(sb.toString().trim());

        // Прокручиваем к результату
        cardResult.post(() -> {
            android.widget.ScrollView sv = (android.widget.ScrollView) cardResult.getParent();
            if (sv != null) {
                sv.smoothScrollTo(0, cardResult.getTop());
            }
        });

        if (firstRun) {
            new AlertDialog.Builder(this)
                    .setTitle("Результат сохранён")
                    .setMessage("Дальше можно вести дневник: система будет подбирать "
                            + "техники и отслеживать динамику состояния.")
                    .setPositiveButton("Начать работу", (d, w) -> goToMain())
                    .setCancelable(false)
                    .show();
        }
    }

    private void confirmSkip() {
        new AlertDialog.Builder(this)
                .setTitle("Пропустить опросники?")
                .setMessage("Их можно пройти позже в разделе «Динамика».\n\n"
                        + "Опросники помогают точнее оценивать ваше состояние "
                        + "и подбирать подходящие техники.")
                .setPositiveButton("Пропустить", (d, w) -> {
                    db.setSetting("tests_skipped", Database.now());
                    Ui.toast(this, "Можно пройти позже в разделе «Динамика»");
                    goToMain();
                })
                .setNegativeButton("Пройти сейчас", null)
                .show();
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }

    @Override
    public void onBackPressed() {
        if (firstRun) {
            goToMain();
        } else {
            super.onBackPressed();
        }
    }
}
