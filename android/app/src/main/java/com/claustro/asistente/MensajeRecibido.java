package com.claustro.asistente;

import org.json.JSONObject;

/** Un mensaje guardado por n8n, tal como lo ve el profesor en la bandeja. */
public class MensajeRecibido {

    public String referencia;
    public String fecha;
    public String categoria;
    public String urgencia;
    public String nombre;
    public String contacto;
    public String alumno;
    public String diaMencionado;
    public String mensaje;
    public String resumen;
    public String respuestaSugerida;
    public String clasificadoPor;
    /** JSON original, para pasarlo entre pantallas. */
    public String json;

    public static MensajeRecibido desdeJson(JSONObject o) {
        MensajeRecibido m = new MensajeRecibido();
        m.referencia = o.optString("referencia");
        m.fecha = o.optString("fecha");
        m.categoria = o.optString("categoria", "OTRA");
        m.urgencia = o.optString("urgencia", "BAJA");
        m.nombre = o.optString("nombre");
        m.contacto = o.optString("contacto");
        m.alumno = o.optString("alumno_detectado", o.optString("alumno"));
        m.diaMencionado = o.optString("dia_mencionado");
        m.mensaje = o.optString("mensaje");
        m.resumen = o.optString("resumen", m.mensaje);
        m.respuestaSugerida = o.optString("respuesta_sugerida");
        m.clasificadoPor = o.optString("clasificado_por", "reglas");
        m.json = o.toString();
        return m;
    }

    public boolean esUrgente() {
        return "ALTA".equals(urgencia);
    }

    /** "2026-12-05T18:42:10.123+01:00" → "05/12 18:42" */
    public String fechaCorta() {
        if (fecha == null || fecha.length() < 16) return "";
        return fecha.substring(8, 10) + "/" + fecha.substring(5, 7) + " " + fecha.substring(11, 16);
    }
}
