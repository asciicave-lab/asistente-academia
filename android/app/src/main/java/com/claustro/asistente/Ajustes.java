package com.claustro.asistente;

import android.content.Context;
import android.content.SharedPreferences;

/** Ajustes guardados en el móvil: dónde está n8n y la clave de la app. */
public class Ajustes {

    /** En el emulador de Android, 10.0.2.2 es el ordenador donde corre el emulador. */
    public static final String URL_POR_DEFECTO = "http://10.0.2.2:5678";

    private final SharedPreferences prefs;

    public Ajustes(Context contexto) {
        prefs = contexto.getSharedPreferences("ajustes", Context.MODE_PRIVATE);
    }

    public String url() { return prefs.getString("url", URL_POR_DEFECTO); }

    public String claveApp() { return prefs.getString("claveApp", ""); }

    public boolean configurado() { return !claveApp().isEmpty(); }

    public void guardar(String url, String claveApp) {
        prefs.edit().putString("url", url.trim()).putString("claveApp", claveApp.trim()).apply();
    }

    public ApiN8n api() { return new ApiN8n(url(), claveApp()); }
}
