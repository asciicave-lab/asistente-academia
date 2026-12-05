package com.claustro.asistente;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.claustro.asistente.databinding.ActivityMensajeBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Detalle de un mensaje. La IA propone una respuesta, el profesor la edita y decide:
 *  - Email: n8n la envía (en modo prueba solo la registra).
 *  - Teléfono: se abre WhatsApp con el texto y, al volver, se marca como respondido.
 */
public class MensajeActivity extends AppCompatActivity {

    public static final String EXTRA_JSON = "json";
    public static final String EXTRA_CLAVE = "claveProfesor";

    private ActivityMensajeBinding vista;
    private MensajeRecibido m;
    private String clave;
    /** Se activa al abrir WhatsApp: al volver a la app se pregunta si se envió. */
    private boolean volviendoDeWhatsapp;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityMensajeBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        try {
            m = MensajeRecibido.desdeJson(new JSONObject(getIntent().getStringExtra(EXTRA_JSON)));
        } catch (JSONException | NullPointerException e) {
            finish();
            return;
        }
        clave = getIntent().getStringExtra(EXTRA_CLAVE);

        Barra.configurar(this, vista.barra, m.referencia, true);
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
                ? "Propuesta por la IA (Gemini) · " + getString(R.string.respuesta_revisar)
                : "Propuesta por reglas (sin IA) · " + getString(R.string.respuesta_revisar));

        if (m.contactoEsEmail()) {
            vista.botonPrincipal.setText("Enviar por email");
            vista.avisoCanal.setText("Se enviará a " + m.contacto + " a través de n8n.");
            vista.botonPrincipal.setOnClickListener(v -> enviar("email"));
            vista.botonMarcar.setVisibility(View.GONE);
        } else {
            vista.botonPrincipal.setText("Abrir WhatsApp");
            vista.avisoCanal.setText("Es un teléfono: se abrirá WhatsApp con tu respuesta ya escrita. "
                    + "Cuando la envíes, vuelve aquí para marcarla como respondida.");
            vista.botonPrincipal.setOnClickListener(v -> abrirWhatsapp());
            vista.botonMarcar.setOnClickListener(v -> enviar("whatsapp"));
        }
        vista.botonCopiar.setOnClickListener(v -> copiar());
        pintarEstado();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (volviendoDeWhatsapp && !m.respondido) {
            volviendoDeWhatsapp = false;
            new MaterialAlertDialogBuilder(this)
                    .setTitle("¿Has enviado la respuesta?")
                    .setMessage("Si ya la has mandado por WhatsApp, márcala como respondida para que no siga pendiente.")
                    .setNegativeButton("Todavía no", null)
                    .setPositiveButton("Marcar respondido", (d, w) -> enviar("whatsapp"))
                    .show();
        }
    }

    private void pintarEstado() {
        vista.etiqueta.setText(Categorias.nombre(m.categoria)
                + (m.esUrgente() ? " · URGENTE" : "") + (m.respondido ? " · RESPONDIDO" : ""));
        vista.grupoRespondido.setVisibility(m.respondido ? View.VISIBLE : View.GONE);
        vista.grupoResponder.setVisibility(m.respondido ? View.GONE : View.VISIBLE);
        if (m.respondido) {
            vista.respondidoTitulo.setText(m.descripcionRespuesta());
            vista.respondidoTexto.setText(m.respuestaTexto);
        }
    }

    private String textoRespuesta() {
        return vista.respuesta.getText() == null ? "" : vista.respuesta.getText().toString().trim();
    }

    private void enviar(String canal) {
        String texto = textoRespuesta();
        if (texto.length() < 5) {
            vista.respuesta.setError("Escribe la respuesta");
            return;
        }
        cargando(true);
        Ajustes ajustes = new Ajustes(this);
        Tareas.ejecutar(() -> ajustes.api().enviarRespuesta(clave, m.referencia, texto, canal), confirmacion -> {
            cargando(false);
            m.respondido = true;
            m.respuestaCanal = canal;
            m.respuestaModo = confirmacion.modo;
            m.respuestaFecha = confirmacion.fecha; // hora de n8n (Madrid), no la del móvil
            m.respuestaTexto = texto;
            pintarEstado();
            new MaterialAlertDialogBuilder(this).setMessage(confirmacion.mensaje).setPositiveButton("Vale", null).show();
        }, error -> {
            cargando(false);
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private void cargando(boolean si) {
        vista.progreso.setVisibility(si ? View.VISIBLE : View.GONE);
        vista.botonPrincipal.setEnabled(!si);
        vista.botonMarcar.setEnabled(!si);
    }

    private void copiar() {
        ClipboardManager portapapeles = getSystemService(ClipboardManager.class);
        portapapeles.setPrimaryClip(ClipData.newPlainText("Respuesta", textoRespuesta()));
        Toast.makeText(this, "Respuesta copiada", Toast.LENGTH_SHORT).show();
    }

    private void abrirWhatsapp() {
        String numero = m.contacto.replaceAll("[^0-9]", "");
        if (numero.length() == 9) numero = "34" + numero; // móvil español sin prefijo
        Intent intent = new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/" + numero + "?text=" + Uri.encode(textoRespuesta())));
        try {
            volviendoDeWhatsapp = true;
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            volviendoDeWhatsapp = false;
            Toast.makeText(this, "No se puede abrir WhatsApp; copia la respuesta.", Toast.LENGTH_LONG).show();
        }
    }
}
