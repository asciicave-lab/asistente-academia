package com.claustro.asistente;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * En Android no se puede usar la red en el hilo principal (el de la pantalla): la app se congelaría.
 * Esto ejecuta el trabajo en segundo plano y devuelve el resultado al hilo principal.
 */
public final class Tareas {

    public interface Trabajo<T> { T hacer() throws ApiN8n.ErrorApi; }
    public interface Exito<T> { void con(T resultado); }
    public interface Fallo { void con(ApiN8n.ErrorApi error); }

    private static final ExecutorService HILOS = Executors.newFixedThreadPool(2);
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private Tareas() {}

    public static <T> void ejecutar(Trabajo<T> trabajo, Exito<T> exito, Fallo fallo) {
        HILOS.execute(() -> {
            try {
                T resultado = trabajo.hacer();
                PRINCIPAL.post(() -> exito.con(resultado));
            } catch (ApiN8n.ErrorApi e) {
                PRINCIPAL.post(() -> fallo.con(e));
            }
        });
    }
}
