package com.ymods.dialogmaker;

import android.content.Context;
import android.content.SharedPreferences;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Guarda a ultima configuracao para o usuario nao perder a personalizacao. */
public final class Prefs {

    private static final String DIALOG = "dialog_maker_config";
    private static final String TOAST = "toast_maker_config";

    private Prefs() {
    }

    // ---- dialog (compatibilidade) ----
    public static void save(Context ctx, DialogConfig cfg) { save(ctx, DIALOG, cfg); }
    public static void load(Context ctx, DialogConfig cfg) { load(ctx, DIALOG, cfg); }

    // ---- toast ----
    public static void saveToast(Context ctx, ToastConfig cfg) { save(ctx, TOAST, cfg); }
    public static void loadToast(Context ctx, ToastConfig cfg) { load(ctx, TOAST, cfg); }

    // ---- generico (reflexao sobre os campos publicos) ----
    public static void save(Context ctx, String name, Object cfg) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(name, 0).edit();
        try {
            for (Field f : cfg.getClass().getFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Class<?> t = f.getType();
                if (t == String.class) e.putString(f.getName(), (String) f.get(cfg));
                else if (t == int.class) e.putInt(f.getName(), f.getInt(cfg));
                else if (t == float.class) e.putFloat(f.getName(), f.getFloat(cfg));
                else if (t == boolean.class) e.putBoolean(f.getName(), f.getBoolean(cfg));
            }
        } catch (IllegalAccessException ignored) {
        }
        e.apply();
    }

    public static void load(Context ctx, String name, Object cfg) {
        SharedPreferences p = ctx.getSharedPreferences(name, 0);
        try {
            for (Field f : cfg.getClass().getFields()) {
                if (Modifier.isStatic(f.getModifiers()) || !p.contains(f.getName())) continue;
                Class<?> t = f.getType();
                if (t == String.class) f.set(cfg, p.getString(f.getName(), (String) f.get(cfg)));
                else if (t == int.class) f.setInt(cfg, p.getInt(f.getName(), f.getInt(cfg)));
                else if (t == float.class) f.setFloat(cfg, p.getFloat(f.getName(), f.getFloat(cfg)));
                else if (t == boolean.class) f.setBoolean(cfg, p.getBoolean(f.getName(), f.getBoolean(cfg)));
            }
        } catch (IllegalAccessException | ClassCastException ignored) {
        }
    }
}
