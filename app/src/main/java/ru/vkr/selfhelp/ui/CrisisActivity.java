package ru.vkr.selfhelp.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.data.Seeds;

/** Экстренные контакты. Телефоны кликабельны. */
public class CrisisActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crisis);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.crisis_disclaimer)).setText(Seeds.DISCLAIMER);

        LinearLayout container = findViewById(R.id.contacts_container);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (String[] contact : Seeds.CRISIS_CONTACTS) {
            View card = inflater.inflate(R.layout.item_contact, container, false);
            ((TextView) card.findViewById(R.id.contact_name)).setText(contact[0]);
            ((TextView) card.findViewById(R.id.contact_phone)).setText(contact[1]);

            final String phone = contact[1];
            card.setOnClickListener(v -> {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone));
                try {
                    startActivity(dial);
                } catch (Exception ignored) {
                }
            });

            container.addView(card);
        }
    }
}
