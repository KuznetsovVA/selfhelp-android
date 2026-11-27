package ru.vkr.selfhelp;

import android.app.Application;
import android.os.Environment;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Приложение с записью непойманных исключений в файл.
 *
 * Если приложение падает, текст ошибки сохраняется в
 * Android/data/ru.vkr.selfhelp/files/crash.txt — файл можно посмотреть
 * на телефоне через любой файловый менеджер или передать на компьютер.
 */
public class SelfhelpApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        final Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                saveCrash(throwable);
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    private void saveCrash(Throwable t) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());
        pw.println(getString(R.string.crash_date, date));
        pw.println(getString(R.string.crash_device, android.os.Build.MANUFACTURER + " "
                + android.os.Build.MODEL));
        pw.println(getString(R.string.crash_android, android.os.Build.VERSION.RELEASE,
                android.os.Build.VERSION.SDK_INT));
        pw.println();
        t.printStackTrace(pw);
        pw.flush();

        File dir = getExternalFilesDir(null);
        if (dir == null) {
            dir = new File(getFilesDir(), "crashes");
        }
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = new File(dir, "crash.txt");
        try (FileWriter fw = new FileWriter(file, false)) {
            fw.write(sw.toString());
        } catch (Exception ignored) {
        }
    }
}
