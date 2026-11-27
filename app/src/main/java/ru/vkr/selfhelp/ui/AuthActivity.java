package ru.vkr.selfhelp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.vkr.selfhelp.R;
import ru.vkr.selfhelp.data.Database;
import ru.vkr.selfhelp.util.Ui;

/** Вход и регистрация. При регистрации фиксируется согласие на обработку данных. */
public class AuthActivity extends AppCompatActivity {

    private LinearLayout groupLogin;
    private LinearLayout groupRegister;
    private Button tabLogin;
    private Button tabRegister;
    private TextView authError;

    private EditText loginEmail;
    private EditText loginPassword;
    private EditText regEmail;
    private EditText regPassword;
    private CheckBox regConsent;

    private Database db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Диагностика: любая ошибка при старте показывается на экране,
        // а не приводит к молчаливому закрытию приложения.
        try {
            setup();
        } catch (Throwable t) {
            showFatalError(t);
        }
    }

    private void setup() {
        db = Database.get(this);

        // Если пользователь уже вошёл — проверяем, пройден ли первичный опрос
        if (Ui.isLoggedIn(this)) {
            String email = Ui.currentUser(this);
            if (!db.hasIntake(email)) {
                // Уже вошёл, но опрос не пройден (например, приложение закрыли)
                startActivity(new Intent(this, IntakeActivity.class));
                finish();
                return;
            }
            openMain();
            return;
        }

        setContentView(R.layout.activity_auth);

        groupLogin = findViewById(R.id.group_login);
        groupRegister = findViewById(R.id.group_register);
        tabLogin = findViewById(R.id.tab_login);
        tabRegister = findViewById(R.id.tab_register);
        authError = findViewById(R.id.auth_error);

        loginEmail = findViewById(R.id.login_email);
        loginPassword = findViewById(R.id.login_password);
        regEmail = findViewById(R.id.reg_email);
        regPassword = findViewById(R.id.reg_password);
        regConsent = findViewById(R.id.reg_consent);

        tabLogin.setOnClickListener(v -> showTab(true));
        tabRegister.setOnClickListener(v -> showTab(false));

        findViewById(R.id.btn_login).setOnClickListener(v -> doLogin());
        findViewById(R.id.btn_register).setOnClickListener(v -> doRegister());
    }

    /** Показывает текст ошибки вместо закрытия приложения. */
    private void showFatalError(Throwable t) {
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText(getString(R.string.error_startup, sw.toString()));
        tv.setTextSize(11f);
        tv.setPadding(32, 64, 32, 32);
        tv.setTextColor(0xFFB2543E);
        scroll.addView(tv);

        setContentView(scroll);

        // Дублируем в файл для последующего анализа
        try {
            java.io.File f = new java.io.File(getExternalFilesDir(null), "startup-error.txt");
            java.io.FileWriter fw = new java.io.FileWriter(f, false);
            fw.write(sw.toString());
            fw.close();
        } catch (Exception ignored) {
        }
    }

    private void showTab(boolean login) {
        groupLogin.setVisibility(login ? View.VISIBLE : View.GONE);
        groupRegister.setVisibility(login ? View.GONE : View.VISIBLE);
        tabLogin.setBackgroundResource(login ? R.drawable.bg_button_primary : android.R.color.transparent);
        tabLogin.setTextColor(getColor(login ? R.color.white : R.color.muted));
        tabRegister.setBackgroundResource(login ? android.R.color.transparent : R.drawable.bg_button_primary);
        tabRegister.setTextColor(getColor(login ? R.color.muted : R.color.white));
        authError.setVisibility(View.GONE);
    }

    private void doLogin() {
        String email = loginEmail.getText().toString().trim().toLowerCase();
        String pass = loginPassword.getText().toString();

        if (email.isEmpty() || pass.isEmpty()) {
            showError(getString(R.string.error_empty_credentials));
            return;
        }
        String stored = db.getPasswordHash(email);
        if (stored == null) {
            showError(getString(R.string.error_user_not_found));
            return;
        }
        if (!stored.equals(Ui.hashPassword(pass))) {
            showError(getString(R.string.error_wrong_password));
            return;
        }
        Ui.setLoggedIn(this, email);
        openMain();
    }

    private void doRegister() {
        String email = regEmail.getText().toString().trim().toLowerCase();
        String pass = regPassword.getText().toString();

        if (email.isEmpty() || !email.contains("@")) {
            showError(getString(R.string.error_invalid_email));
            return;
        }
        if (pass.length() < 6) {
            showError(getString(R.string.error_short_password));
            return;
        }
        if (!regConsent.isChecked()) {
            showError(getString(R.string.error_no_consent));
            return;
        }
        if (db.userExists(email)) {
            showError(getString(R.string.error_user_exists));
            return;
        }

        db.createUser(email, Ui.hashPassword(pass), Database.now());
        Ui.setLoggedIn(this, email);
        Ui.toast(this, getString(R.string.success_account_created));

        // После согласия — краткий опрос, затем первичные шкалы
        startActivity(new Intent(this, IntakeActivity.class));
        finish();
    }

    private void showError(String msg) {
        authError.setText(msg);
        authError.setVisibility(View.VISIBLE);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
