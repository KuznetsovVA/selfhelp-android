package ru.vkr.selfhelp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.util.Ui;

/**
 * Первичный опрос после согласия с ФЗ-152.
 *
 * Порядок: регистрация → согласие → краткий опрос о лечении и учёте →
 * первичные опросники → работа с приложением.
 */
public class IntakeActivity extends AppCompatActivity {

    private Database db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intake);

        db = Database.get(this);

        RadioGroup medicationGroup = findViewById(R.id.group_medication);
        RadioGroup treatmentGroup = findViewById(R.id.group_treatment);
        EditText medicationNote = findViewById(R.id.medication_note);
        EditText treatmentNote = findViewById(R.id.treatment_note);

        // Поле уточнения показываем только при ответе «Да»
        medicationGroup.setOnCheckedChangeListener((g, checkedId) ->
                medicationNote.setVisibility(checkedId == R.id.med_yes ? View.VISIBLE : View.GONE));

        treatmentGroup.setOnCheckedChangeListener((g, checkedId) ->
                treatmentNote.setVisibility(checkedId == R.id.treat_yes ? View.VISIBLE : View.GONE));

        findViewById(R.id.btn_intake_next).setOnClickListener(v -> {
            if (medicationGroup.getCheckedRadioButtonId() == -1) {
                Ui.toast(this, getString(R.string.error_medication_unanswered));
                return;
            }
            if (treatmentGroup.getCheckedRadioButtonId() == -1) {
                Ui.toast(this, getString(R.string.error_treatment_unanswered));
                return;
            }

            boolean onMedication = medicationGroup.getCheckedRadioButtonId() == R.id.med_yes;
            boolean inTreatment = treatmentGroup.getCheckedRadioButtonId() == R.id.treat_yes;

            String email = Ui.currentUser(this);
            db.saveIntake(
                    email,
                    onMedication,
                    onMedication ? medicationNote.getText().toString().trim() : "",
                    inTreatment,
                    inTreatment ? treatmentNote.getText().toString().trim() : ""
            );

            // Далее — первичные опросники (по желанию, но предлагаются сразу)
            startActivity(new Intent(this, TestActivity.class)
                    .putExtra(TestActivity.EXTRA_FIRST_RUN, true));
            finish();
        });
    }
}
