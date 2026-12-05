package com.claustro.asistente;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.claustro.asistente.databinding.ActivityAjustesBinding;

/** Dónde está n8n y con qué clave hablarle. */
public class AjustesActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        ActivityAjustesBinding vista = ActivityAjustesBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());
        Barra.configurar(this, vista.barra, getString(R.string.ajustes), true);

        Ajustes ajustes = new Ajustes(this);
        vista.campoUrl.setText(ajustes.url());
        vista.campoClave.setText(ajustes.claveApp());

        vista.botonGuardar.setOnClickListener(v -> {
            String url = vista.campoUrl.getText() == null ? "" : vista.campoUrl.getText().toString().trim();
            String clave = vista.campoClave.getText() == null ? "" : vista.campoClave.getText().toString().trim();
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                vista.campoUrl.setError("Debe empezar por http:// o https://");
                return;
            }
            if (clave.isEmpty()) {
                vista.campoClave.setError("Obligatoria");
                return;
            }
            ajustes.guardar(url, clave);
            Toast.makeText(this, "Ajustes guardados", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
