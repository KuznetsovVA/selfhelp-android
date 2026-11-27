package ru.vkr.selfhelp.analysis;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Анализ на сервере.
 *
 * Отправляет текст записи на серверный эндпоинт и разбирает ответ.
 * Применяется, когда в настройках указан адрес сервера.
 */
public class RemoteAnalyzer implements Analyzer {

    private static final int TIMEOUT_MS = 8000;

    private final String baseUrl;
    private final String token;

    public RemoteAnalyzer(String baseUrl, String token) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        this.token = token;
    }

    @Override
    public DecisionTreeAnalyzer.Result analyze(String text) throws Exception {
        URL url = new URL(baseUrl + "/api/analyze");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(TIMEOUT_MS);
        conn.setReadTimeout(TIMEOUT_MS);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }

        JSONObject body = new JSONObject();
        body.put("text", text);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new IllegalStateException("Сервер вернул код " + code);
        }

        String raw = readAll(conn.getInputStream());
        JSONObject json = new JSONObject(raw);

        DecisionTreeAnalyzer.Result r = new DecisionTreeAnalyzer.Result();
        r.sentiment = json.optString("sentiment", "neutral");
        r.score = (float) json.optDouble("sentiment_score", 0);
        r.techniqueId = json.optInt("technique_id", 0);
        r.summary = json.optString("summary", "");

        JSONArray d = json.optJSONArray("distortions");
        if (d != null) {
            for (int i = 0; i < d.length(); i++) {
                JSONObject item = d.optJSONObject(i);
                r.distortions.add(item != null ? item.optString("name", "") : d.optString(i));
            }
        }
        JSONArray t = json.optJSONArray("triggers");
        if (t != null) {
            for (int i = 0; i < t.length(); i++) {
                JSONObject item = t.optJSONObject(i);
                r.triggers.add(item != null ? item.optString("name", "") : t.optString(i));
            }
        }
        return r;
    }

    @Override
    public String name() {
        return "на сервере";
    }

    private static String readAll(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }
}
