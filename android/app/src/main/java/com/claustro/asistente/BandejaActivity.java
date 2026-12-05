package com.claustro.asistente;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.claustro.asistente.databinding.ActivityBandejaBinding;
import com.claustro.asistente.databinding.ItemMensajeBinding;
import java.util.ArrayList;
import java.util.List;

/** Zona del profesor: lista de mensajes que n8n ha guardado y clasificado. */
public class BandejaActivity extends AppCompatActivity {

    public static final String EXTRA_CLAVE = "claveProfesor";

    private ActivityBandejaBinding vista;
    private final Adaptador adaptador = new Adaptador();
    private String clave;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        vista = ActivityBandejaBinding.inflate(getLayoutInflater());
        setContentView(vista.getRoot());

        clave = getIntent().getStringExtra(EXTRA_CLAVE);
        Barra.configurar(this, vista.barra, getString(R.string.zona_profesor), true);
        vista.barra.inflateMenu(R.menu.menu_bandeja);
        vista.barra.setOnMenuItemClickListener(item -> {
            cargar();
            return true;
        });

        vista.lista.setLayoutManager(new LinearLayoutManager(this));
        vista.lista.setAdapter(adaptador);
    }

    /** Se recarga cada vez que se vuelve a la bandeja (por ejemplo, después de responder un mensaje). */
    @Override
    protected void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        vista.progreso.setVisibility(View.VISIBLE);
        Ajustes ajustes = new Ajustes(this);
        Tareas.ejecutar(() -> ajustes.api().obtenerBandeja(clave), bandeja -> {
            vista.progreso.setVisibility(View.GONE);
            vista.resumen.setText(bandeja.total + " mensajes · " + bandeja.pendientes + " pendientes · "
                    + bandeja.urgentes + " urgentes");
            vista.vacio.setVisibility(bandeja.mensajes.isEmpty() ? View.VISIBLE : View.GONE);
            adaptador.poner(bandeja.mensajes);
        }, error -> {
            vista.progreso.setVisibility(View.GONE);
            Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
            if (error.codigoHttp == 401) finish(); // clave incorrecta: fuera
        });
    }

    private class Adaptador extends RecyclerView.Adapter<Adaptador.Fila> {

        private final List<MensajeRecibido> mensajes = new ArrayList<>();

        void poner(List<MensajeRecibido> nuevos) {
            mensajes.clear();
            mensajes.addAll(nuevos);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo) {
            return new Fila(ItemMensajeBinding.inflate(LayoutInflater.from(padre.getContext()), padre, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Fila fila, int posicion) {
            MensajeRecibido m = mensajes.get(posicion);
            int color = ContextCompat.getColor(BandejaActivity.this, Categorias.color(m.categoria));
            fila.vista.franja.setBackgroundColor(color);
            fila.vista.etiqueta.setText(Categorias.nombre(m.categoria));
            fila.vista.etiqueta.setBackgroundTintList(ColorStateList.valueOf(color));
            fila.vista.urgente.setVisibility(m.esUrgente() ? View.VISIBLE : View.GONE);
            fila.vista.estado.setText(m.respondido ? "✓ Respondido" : "Pendiente");
            fila.vista.estado.setTextColor(ContextCompat.getColor(BandejaActivity.this,
                    m.respondido ? R.color.verde : R.color.texto_suave));
            fila.vista.getRoot().setAlpha(m.respondido ? 0.7f : 1f);
            fila.vista.fecha.setText(m.fechaCorta());
            fila.vista.nombre.setText(m.alumno.isEmpty() ? m.nombre : m.nombre + " · " + m.alumno);
            fila.vista.resumen.setText(m.resumen);
            fila.vista.getRoot().setOnClickListener(v -> {
                Intent abrir = new Intent(BandejaActivity.this, MensajeActivity.class);
                abrir.putExtra(MensajeActivity.EXTRA_JSON, m.json);
                abrir.putExtra(MensajeActivity.EXTRA_CLAVE, clave);
                startActivity(abrir);
            });
        }

        @Override
        public int getItemCount() {
            return mensajes.size();
        }

        class Fila extends RecyclerView.ViewHolder {
            final ItemMensajeBinding vista;

            Fila(ItemMensajeBinding vista) {
                super(vista.getRoot());
                this.vista = vista;
            }
        }
    }
}
