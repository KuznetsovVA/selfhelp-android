package ru.vkr.selfhelp.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.data.Seeds;
import ru.vkr.selfhelp.model.Psychologist;
import ru.vkr.selfhelp.util.Ui;

/** Каталог специалистов и оформление заявки. */
public class PsychologistsActivity extends AppCompatActivity {

    private Database db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);

        db = Database.get(this);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        LinearLayout container = findViewById(R.id.techniques_container);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Psychologist p : Seeds.PSYCHOLOGISTS) {
            View card = inflater.inflate(R.layout.item_psychologist, container, false);

            ((TextView) card.findViewById(R.id.psy_name)).setText(p.name);
            ((TextView) card.findViewById(R.id.psy_spec)).setText(p.specialization);
            ((TextView) card.findViewById(R.id.psy_meta)).setText(
                    getString(R.string.psychologist_meta, p.format,
                            p.experienceYears, p.priceRub, String.valueOf(p.rating)));

            Button btn = card.findViewById(R.id.psy_request);
            btn.setOnClickListener(v -> {
                db.insertRequest(p.id);
                Ui.toast(this, getString(R.string.request_created));
            });

            container.addView(card);
        }
    }
}
