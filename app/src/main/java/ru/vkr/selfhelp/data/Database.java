package ru.vkr.selfhelp.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import ru.vkr.selfhelp.model.DiaryEntry;
import ru.vkr.selfhelp.model.TestResult;

/**
 * Локальное хранилище на SQLite.
 *
 * Схема повторяет серверную: пользователи, записи дневника, результаты
 * опросников, заявки. Все данные остаются на устройстве.
 */
public class Database extends SQLiteOpenHelper {

    private static final String NAME = "selfhelp.db";
    /**
     * Версия схемы. При любом изменении структуры таблиц её нужно увеличивать,
     * иначе на устройстве, где база уже создана, новые таблицы не появятся
     * (ошибка «no such table»).
     *
     * 1 — users, entries, test_results, requests, settings
     * 2 — добавлена intake (первичный опрос)
     */
    private static final int VERSION = 2;

    private static Database instance;

    public static synchronized Database get(Context context) {
        if (instance == null) {
            instance = new Database(context.getApplicationContext());
        }
        return instance;
    }

    private Database(Context context) {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT UNIQUE NOT NULL, " +
                "password_hash TEXT NOT NULL, " +
                "consent_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE entries (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "text TEXT NOT NULL, " +
                "mood INTEGER NOT NULL DEFAULT 0, " +
                "created_at TEXT NOT NULL, " +
                "sentiment TEXT NOT NULL, " +
                "sentiment_score REAL NOT NULL, " +
                "distortions TEXT NOT NULL, " +
                "triggers TEXT NOT NULL, " +
                "technique_id INTEGER NOT NULL DEFAULT 0, " +
                "summary TEXT NOT NULL)");

        db.execSQL("CREATE TABLE test_results (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "scale TEXT NOT NULL, " +
                "answers TEXT NOT NULL, " +
                "score INTEGER NOT NULL, " +
                "level TEXT NOT NULL, " +
                "crisis INTEGER NOT NULL, " +
                "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE requests (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "psychologist_id INTEGER NOT NULL, " +
                "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE settings (" +
                "key TEXT PRIMARY KEY, " +
                "value TEXT)");

        // Первичный опрос при онбординге: сведения о лечении и учёте.
        // Нужны, чтобы система корректно интерпретировала состояние
        // и не предлагала упражнения, неуместные при терапии.
        createIntakeTableIfMissing(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Безопасная миграция: данные пользователя НЕ удаляются.
        // Каждый шаг добавляет только новые объекты.
        if (oldVersion < 2) {
            createIntakeTableIfMissing(db);
        }
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Откат версии не ломает данные: ничего не удаляем.
    }

    /**
     * Создаёт таблицу intake, если её ещё нет.
     * Используется и в onCreate, и в миграции — один источник истины.
     */
    private static void createIntakeTableIfMissing(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS intake (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "email TEXT NOT NULL, " +
                "on_medication INTEGER NOT NULL DEFAULT 0, " +
                "medication_note TEXT, " +
                "in_treatment INTEGER NOT NULL DEFAULT 0, " +
                "treatment_note TEXT, " +
                "completed_at TEXT NOT NULL)");
    }

    // ------------------------------------------------------------------ //
    //  Первичный опрос (intake)
    // ------------------------------------------------------------------ //

    public void saveIntake(String email, boolean onMedication, String medicationNote,
                           boolean inTreatment, String treatmentNote) {
        ContentValues v = new ContentValues();
        v.put("email", email);
        v.put("on_medication", onMedication ? 1 : 0);
        v.put("medication_note", medicationNote == null ? "" : medicationNote);
        v.put("in_treatment", inTreatment ? 1 : 0);
        v.put("treatment_note", treatmentNote == null ? "" : treatmentNote);
        v.put("completed_at", now());
        getWritableDatabase().insert("intake", null, v);
    }

    public boolean hasIntake(String email) {
        try {
            Cursor c = getReadableDatabase().rawQuery(
                    "SELECT 1 FROM intake WHERE email = ? LIMIT 1", new String[]{email});
            boolean exists = c.moveToFirst();
            c.close();
            return exists;
        } catch (android.database.sqlite.SQLiteException e) {
            // Таблицы ещё нет (старая база) — создаём и считаем, что опрос не пройден.
            createIntakeTableIfMissing(getWritableDatabase());
            return false;
        }
    }

    /** Возвращает [onMedication, inTreatment] или null, если опрос не пройден. */
    public boolean[] getIntake(String email) {
        try {
            Cursor c = getReadableDatabase().rawQuery(
                    "SELECT on_medication, in_treatment FROM intake WHERE email = ? " +
                            "ORDER BY id DESC LIMIT 1", new String[]{email});
            boolean[] result = null;
            if (c.moveToFirst()) {
                result = new boolean[]{c.getInt(0) == 1, c.getInt(1) == 1};
            }
            c.close();
            return result;
        } catch (android.database.sqlite.SQLiteException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ //
    //  Пользователи
    // ------------------------------------------------------------------ //

    public boolean userExists(String email) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM users WHERE email = ?", new String[]{email});
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public void createUser(String email, String passwordHash, String consentAt) {
        ContentValues v = new ContentValues();
        v.put("email", email);
        v.put("password_hash", passwordHash);
        v.put("consent_at", consentAt);
        getWritableDatabase().insert("users", null, v);
    }

    public String getPasswordHash(String email) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT password_hash FROM users WHERE email = ?", new String[]{email});
        String hash = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return hash;
    }

    public String getConsentAt(String email) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT consent_at FROM users WHERE email = ?", new String[]{email});
        String at = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return at;
    }

    // ------------------------------------------------------------------ //
    //  Дневник
    // ------------------------------------------------------------------ //

    public long insertEntry(DiaryEntry e) {
        ContentValues v = new ContentValues();
        v.put("text", e.text);
        v.put("mood", e.mood);
        v.put("created_at", e.createdAt);
        v.put("sentiment", e.sentiment);
        v.put("sentiment_score", e.sentimentScore);
        v.put("distortions", joinList(e.distortions));
        v.put("triggers", joinList(e.triggers));
        v.put("technique_id", e.techniqueId);
        v.put("summary", e.summary);
        long id = getWritableDatabase().insert("entries", null, v);
        e.id = id;
        return id;
    }

    public List<DiaryEntry> getEntries() {
        List<DiaryEntry> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM entries ORDER BY id DESC", null);
        while (c.moveToNext()) {
            list.add(readEntry(c));
        }
        c.close();
        return list;
    }

    /** Записи в хронологическом порядке — для графиков. */
    public List<DiaryEntry> getEntriesAsc() {
        List<DiaryEntry> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM entries ORDER BY id ASC", null);
        while (c.moveToNext()) {
            list.add(readEntry(c));
        }
        c.close();
        return list;
    }

    private DiaryEntry readEntry(Cursor c) {
        DiaryEntry e = new DiaryEntry();
        e.id = c.getLong(c.getColumnIndexOrThrow("id"));
        e.text = c.getString(c.getColumnIndexOrThrow("text"));
        e.mood = c.getInt(c.getColumnIndexOrThrow("mood"));
        e.createdAt = c.getString(c.getColumnIndexOrThrow("created_at"));
        e.sentiment = c.getString(c.getColumnIndexOrThrow("sentiment"));
        e.sentimentScore = c.getFloat(c.getColumnIndexOrThrow("sentiment_score"));
        e.distortions = splitList(c.getString(c.getColumnIndexOrThrow("distortions")));
        e.triggers = splitList(c.getString(c.getColumnIndexOrThrow("triggers")));
        e.techniqueId = c.getInt(c.getColumnIndexOrThrow("technique_id"));
        e.summary = c.getString(c.getColumnIndexOrThrow("summary"));
        return e;
    }

    public int countEntries() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM entries", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ------------------------------------------------------------------ //
    //  Тесты
    // ------------------------------------------------------------------ //

    public void insertTest(TestResult r) {
        ContentValues v = new ContentValues();
        v.put("scale", r.scale);
        v.put("answers", joinInts(r.answers));
        v.put("score", r.score);
        v.put("level", r.level);
        v.put("crisis", r.crisis ? 1 : 0);
        v.put("created_at", r.createdAt);
        getWritableDatabase().insert("test_results", null, v);
    }

    public List<TestResult> getTests() {
        List<TestResult> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM test_results ORDER BY id ASC", null);
        while (c.moveToNext()) {
            list.add(new TestResult(
                    c.getString(c.getColumnIndexOrThrow("scale")),
                    splitInts(c.getString(c.getColumnIndexOrThrow("answers"))),
                    c.getInt(c.getColumnIndexOrThrow("score")),
                    c.getString(c.getColumnIndexOrThrow("level")),
                    c.getInt(c.getColumnIndexOrThrow("crisis")) == 1,
                    c.getString(c.getColumnIndexOrThrow("created_at"))));
        }
        c.close();
        return list;
    }

    public TestResult getLastTest(String scale) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM test_results WHERE scale = ? ORDER BY id DESC LIMIT 1",
                new String[]{scale});
        TestResult r = null;
        if (c.moveToFirst()) {
            r = new TestResult(
                    c.getString(c.getColumnIndexOrThrow("scale")),
                    splitInts(c.getString(c.getColumnIndexOrThrow("answers"))),
                    c.getInt(c.getColumnIndexOrThrow("score")),
                    c.getString(c.getColumnIndexOrThrow("level")),
                    c.getInt(c.getColumnIndexOrThrow("crisis")) == 1,
                    c.getString(c.getColumnIndexOrThrow("created_at")));
        }
        c.close();
        return r;
    }

    // ------------------------------------------------------------------ //
    //  Заявки
    // ------------------------------------------------------------------ //

    public void insertRequest(int psychologistId) {
        ContentValues v = new ContentValues();
        v.put("psychologist_id", psychologistId);
        v.put("created_at", now());
        getWritableDatabase().insert("requests", null, v);
    }

    public int countRequests() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM requests", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ------------------------------------------------------------------ //
    //  Настройки
    // ------------------------------------------------------------------ //

    public String getSetting(String key, String def) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT value FROM settings WHERE key = ?", new String[]{key});
        String v = c.moveToFirst() ? c.getString(0) : def;
        c.close();
        return v;
    }

    public void setSetting(String key, String value) {
        ContentValues v = new ContentValues();
        v.put("key", key);
        v.put("value", value);
        getWritableDatabase().insertWithOnConflict(
                "settings", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ------------------------------------------------------------------ //
    //  Утилиты
    // ------------------------------------------------------------------ //

    public static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(new Date());
    }

    private static String joinList(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append('|');
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static List<String> splitList(String s) {
        List<String> out = new ArrayList<>();
        if (s == null || s.isEmpty()) return out;
        for (String part : s.split("\\|")) {
            if (!part.isEmpty()) out.add(part);
        }
        return out;
    }

    private static String joinInts(int[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    private static int[] splitInts(String s) {
        if (s == null || s.isEmpty()) return new int[0];
        String[] parts = s.split(",");
        int[] arr = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Integer.parseInt(parts[i].trim());
        }
        return arr;
    }
}
