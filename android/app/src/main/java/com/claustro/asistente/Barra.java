package com.claustro.asistente;

import android.app.Activity;
import android.view.View;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.appbar.MaterialToolbar;

/** Configura la barra superior de cada pantalla (título, color, botón de volver y márgenes del sistema). */
public final class Barra {

    private Barra() {}

    public static void configurar(Activity pantalla, MaterialToolbar barra, String titulo, boolean conVolver) {
        barra.setTitle(titulo);
        barra.setTitleTextColor(ContextCompat.getColor(pantalla, R.color.blanco));
        if (conVolver) {
            barra.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
            if (barra.getNavigationIcon() != null) {
                barra.getNavigationIcon().setTint(ContextCompat.getColor(pantalla, R.color.blanco));
            }
            barra.setNavigationOnClickListener(v -> pantalla.finish());
        }
        respetarBarrasDelSistema(pantalla, barra);
    }

    /**
     * Desde Android 15 las apps se dibujan a pantalla completa (edge-to-edge): hay que dejar hueco
     * arriba para la hora y la batería, abajo para la barra de gestos y, cuando sale, para el teclado.
     */
    private static void respetarBarrasDelSistema(Activity pantalla, MaterialToolbar barra) {
        ViewCompat.setOnApplyWindowInsetsListener(barra, (v, insets) -> {
            Insets sistema = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), sistema.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        View raiz = ((android.view.ViewGroup) pantalla.findViewById(android.R.id.content)).getChildAt(0);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets abajo = insets.getInsets(WindowInsetsCompat.Type.navigationBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), abajo.bottom);
            return insets;
        });
    }
}
