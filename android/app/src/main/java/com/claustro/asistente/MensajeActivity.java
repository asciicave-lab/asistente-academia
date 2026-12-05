package com.claustro.asistente;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.claustro.asistente.databinding.ActivityMensajeBinding;
import org.json.JSONException;
import org.json.JSONObject;

/** Detalle de un mensaje con la respuesta que propone la IA. El profesor decide si la envía. */
public class MensajeActivity extends AppCompatActivity {

    public static final String EXTRA_JSON = "json";

    private MensajeRecibido m;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        ActivityMensajeBinding vista = ActivityMensajeBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        try {
            m = MensajeRecibido.desdeJson(new JSONObject(getIntent().getStringExtra(EXTRA_JSON)));
        } catch (JSONException | NullPointerException e) {
            finish();
            return;
        }

        Barra.configurar(this, vista.barra, m.referencia, true);
        vista.etiqueta.setText(Categorias.nombre(m.categoria) + (m.esUrgente() ? " · URGENTE" : ""));
        vista.etiqueta.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, Categorias.color(m.categoria))));

        StringBuilder datos = new StringBuilder()
                .append("De: ").append(m.nombre).append('\n')
                .append("Contacto: ").append(m.contacto).append('\n');
        if (!m.alumno.isEmpty()) datos.append("Alumno: ").append(m.alumno).append('\n');
        if (!m.diaMencionado.isEmpty()) datos.append("Día: ").append(m.diaMencionado).append('\n');
        datos.append("Recibido: ").append(m.fechaCorta());
        vista.datos.setText(datos);

        vista.mensaje.setText(m.mensaje);
        vista.respuesta.setText(m.respuestaSugerida);
        vista.origen.setText("gemini".equals(m.clasificadoPor)
                ? "Clasificado por IA (Gemini) · " + getString(R.string.respuesta_revisar)
                : "Clasificado por reglas (sin IA) · " + getString(R.string.respuesta_revisar));

        vista.botonCopiar.setOnClickListener(v -> copiar());
        vista.botonResponder.setOnClickListener(v -> responder());
    }

    private void copiar() {
        ClipboardManager portapapeles = getSystemService(ClipboardManager.class);
        portapapeles.setPrimaryClip(ClipData.newPlainText("Respuesta", m.respuestaSugerida));
        Toast.makeText(this, "Respuesta copiada", Toast.LENGTH_SHORT).show();
    }

    /** Email si el contacto tiene @; si no, WhatsApp con el número. */
    private void responder() {
        Intent intent;
        if (m.contacto.contains("@")) {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + m.contacto));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Centro de estudios Claustro");
            intent.putExtra(Intent.EXTRA_TEXT, m.respuestaSugerida);
        } else {
            String numero = m.contacto.replaceAll("[^0-9]", "");
            if (numero.length() == 9) numero = "34" + numero; // móvil español sin prefijo
            intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + numero + "?text=" + Uri.encode(m.respuestaSugerida)));
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No hay ninguna app para responder; copia la respuesta.", Toast.LENGTH_LONG).show();
        }
    }
}
