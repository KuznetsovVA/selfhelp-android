package ru.vkr.selfhelp.util;

import android.content.Context;
import android.widget.Toast;

import java.security.MessageDigest;

import ru.vkr.selfhelp.data.Database;

/** Небольшие утилиты, используемые на экранах. */
public final class Ui {

    private Ui() {
    }

    public static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    /** Хэш пароля (SHA-256 с приведением к hex). */
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(password.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(password.hashCode());
        }
    }

    public static boolean isLoggedIn(Context ctx) {
        String user = Database.get(ctx).getSetting("current_user", "");
        return user != null && !user.isEmpty();
    }

    public static void setLoggedIn(Context ctx, String email) {
        Database.get(ctx).setSetting("current_user", email);
    }

    public static void logout(Context ctx) {
        Database.get(ctx).setSetting("current_user", "");
    }

    public static String currentUser(Context ctx) {
        String v = Database.get(ctx).getSetting("current_user", "");
        return (v == null || v.isEmpty()) ? "" : v;
    }
}
