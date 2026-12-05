package com.claustro.asistente;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.claustro.asistente.databinding.ActivityFormularioBinding;

/** Formulario para enviar un mensaje a la academia. Lo recibe n8n, que lo clasifica con IA. */
public class FormularioActivity extends AppCompatActivity {

    public static final String EXTRA_TIPO = "tipo";
    public static final String EXTRA_TITULO = "titulo";

    private ActivityFormularioBinding vista;
    private String tipo;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityFormularioBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        tipo = getIntent().getStringExtra(EXTRA_TIPO);
        Barra.configurar(this, vista.barra, getIntent().getStringExtra(EXTRA_TITULO), true);
        vista.campoMensaje.setHint(pista(tipo));

        vista.botonEnviar.setOnClickListener(v -> enviar());
        vista.botonVolver.setOnClickListener(v -> finish());
    }

    private static String pista(String tipo) {
        switch (tipo) {
            case "FALTA": return "Ej.: Pablo tiene fiebre y no podrá ir a clase el jueves.";
            case "INFORMACION": return "Ej.: ¿Qué horarios tenéis para física de 2.º de Bachillerato?";
            case "CLASE_PRUEBA": return "Ej.: Me gustaría probar una clase de química la semana que viene.";
            default: return "Escribe tu mensaje";
        }
    }

    private String texto(com.google.android.material.textfield.TextInputEditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    private void enviar() {
        String nombre = texto(vista.campoNombre);
        String contacto = texto(vista.campoContacto);
        String alumno = texto(vista.campoAlumno);
        String mensaje = texto(vista.campoMensaje);

        // Comprobación rápida en el móvil (n8n vuelve a validar: nunca hay que fiarse solo del cliente)
        if (nombre.isEmpty() || contacto.isEmpty() || mensaje.length() < 5) {
            mostrarError("Rellena tu nombre, un teléfono o email y el mensaje.");
            return;
        }

        cargando(true);
        Ajustes ajustes = new Ajustes(this);
        Tareas.ejecutar(
                () -> ajustes.api().enviarMensaje(tipo, nombre, contacto, alumno, mensaje),
                this::mostrarResultado,
                error -> {
                    cargando(false);
                    mostrarError(error.getMessage());
                });
    }

    private void mostrarResultado(ApiN8n.Resultado r) {
        vista.grupoFormulario.setVisibility(View.GONE);
        vista.tarjetaResultado.setVisibility(View.VISIBLE);
        vista.resultadoEtiqueta.setText(r.etiqueta);
        vista.resultadoEtiqueta.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, Categorias.color(r.categoria))));
        vista.resultadoMensaje.setText(r.mensaje);
        vista.resultadoReferencia.setText("Referencia: " + r.referencia);
    }

    private void cargando(boolean si) {
        vista.botonEnviar.setEnabled(!si);
        vista.botonEnviar.setText(si ? R.string.enviando : R.string.enviar);
        vista.progreso.setVisibility(si ? View.VISIBLE : View.GONE);
        if (si) vista.textoError.setVisibility(View.GONE);
    }

    private void mostrarError(String texto) {
        vista.textoError.setText(texto);
        vista.textoError.setVisibility(View.VISIBLE);
    }
}
