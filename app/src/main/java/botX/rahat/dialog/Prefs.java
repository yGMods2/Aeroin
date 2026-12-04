package botX.rahat.dialog;

import android.content.Context;
import android.content.SharedPreferences;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Guarda a ultima configuracao para o usuario nao perder a personalizacao. */
public final class Prefs {

    private static final String NAME = "dialog_maker_config";

    private Prefs() {
    }

    public static void save(Context ctx, DialogConfig cfg) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(NAME, 0).edit();
        try {
            for (Field f : DialogConfig.class.getFields()) {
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

    public static void load(Context ctx, DialogConfig cfg) {
        SharedPreferences p = ctx.getSharedPreferences(NAME, 0);
        try {
            for (Field f : DialogConfig.class.getFields()) {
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

    public static void reset(Context ctx) {
        ctx.getSharedPreferences(NAME, 0).edit().clear().apply();
    }
}
