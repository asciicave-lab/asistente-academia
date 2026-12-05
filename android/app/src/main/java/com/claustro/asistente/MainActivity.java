package com.claustro.asistente;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.claustro.asistente.databinding.ActivityMainBinding;
import com.claustro.asistente.databinding.ItemOpcionBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Pantalla de inicio: qué quiere hacer la familia o el alumno. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding vista;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        Barra.configurar(this, vista.barra, getString(R.string.app_name), false);
        vista.barra.inflateMenu(R.menu.menu_main);
        vista.barra.setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, AjustesActivity.class));
            return true;
        });

        opcion(vista.opcionFalta, "🤒", R.string.tipo_falta, R.string.tipo_falta_desc, "FALTA");
        opcion(vista.opcionInfo, "💬", R.string.tipo_info, R.string.tipo_info_desc, "INFORMACION");
        opcion(vista.opcionPrueba, "🎓", R.string.tipo_prueba, R.string.tipo_prueba_desc, "CLASE_PRUEBA");
        opcion(vista.opcionOtra, "✉️", R.string.tipo_otra, R.string.tipo_otra_desc, "OTRA");

        vista.botonProfesor.setOnClickListener(v -> pedirClaveProfesor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        vista.avisoAjustes.setVisibility(new Ajustes(this).configurado() ? View.GONE : View.VISIBLE);
    }

    private void opcion(ItemOpcionBinding tarjeta, String icono, int titulo, int descripcion, String tipo) {
        tarjeta.icono.setText(icono);
        tarjeta.titulo.setText(titulo);
        tarjeta.descripcion.setText(descripcion);
        tarjeta.getRoot().setOnClickListener(v -> {
            if (!new Ajustes(this).configurado()) {
                startActivity(new Intent(this, AjustesActivity.class));
                return;
            }
            Intent abrir = new Intent(this, FormularioActivity.class);
            abrir.putExtra(FormularioActivity.EXTRA_TIPO, tipo);
            abrir.putExtra(FormularioActivity.EXTRA_TITULO, getString(titulo));
            startActivity(abrir);
        });
    }

    private void pedirClaveProfesor() {
        TextInputEditText campo = new TextInputEditText(this);
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        TextInputLayout capa = new TextInputLayout(this);
        capa.setHint(getString(R.string.clave_profesor));
        capa.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);
        capa.addView(campo);
        FrameLayout marco = new FrameLayout(this);
        int margen = (int) (24 * getResources().getDisplayMetrics().density);
        marco.setPadding(margen, margen / 2, margen, 0);
        marco.addView(capa);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.zona_profesor)
                .setView(marco)
                .setNegativeButton(R.string.cancelar, null)
                .setPositiveButton(R.string.entrar, (d, w) -> {
                    String clave = campo.getText() == null ? "" : campo.getText().toString().trim();
                    if (clave.isEmpty()) return;
                    Intent abrir = new Intent(this, BandejaActivity.class);
                    // La clave no se guarda en el móvil: solo vive mientras la bandeja está abierta
                    abrir.putExtra(BandejaActivity.EXTRA_CLAVE, clave);
                    startActivity(abrir);
                })
                .show();
    }
}
