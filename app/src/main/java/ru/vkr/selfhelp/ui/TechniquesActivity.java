package ru.vkr.selfhelp.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.data.Seeds;
import ru.vkr.selfhelp.model.Technique;
import ru.vkr.selfhelp.util.Text;

/** База техник КПТ с пошаговыми инструкциями. */
public class TechniquesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        LinearLayout container = findViewById(R.id.techniques_container);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Technique t : Seeds.TECHNIQUES) {
            View card = inflater.inflate(R.layout.item_technique, container, false);

            ((TextView) card.findViewById(R.id.tech_meta))
                    .setText(getString(R.string.technique_meta, t.category, t.durationMin));
            ((TextView) card.findViewById(R.id.tech_title)).setText(t.title);
            ((TextView) card.findViewById(R.id.tech_desc)).setText(t.description);

            ((TextView) card.findViewById(R.id.tech_targets))
                    .setText(getString(R.string.technique_targets,
                            Text.join(t.targets).toLowerCase()));

            StringBuilder steps = new StringBuilder();
            for (int i = 0; i < t.steps.length; i++) {
                steps.append(i + 1).append(". ").append(t.steps[i]).append('\n');
            }
            ((TextView) card.findViewById(R.id.tech_steps)).setText(steps.toString().trim());

            // Источник методики: важно показать, что техники не выдуманы
            ((TextView) card.findViewById(R.id.tech_source))
                    .setText(getString(R.string.technique_source, t.source));

            container.addView(card);
        }
    }
}
