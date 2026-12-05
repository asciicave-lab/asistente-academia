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
    /** Estado de la respuesta (lo añade n8n al unir mensajes y respuestas). */
    public boolean respondido;
    public String respuestaCanal = "";
    public String respuestaModo = "";
    public String respuestaFecha = "";
    public String respuestaTexto = "";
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
        m.respondido = o.optBoolean("respondido", false);
        JSONObject r = o.optJSONObject("respuesta");
        if (r != null) {
            m.respuestaCanal = r.optString("canal");
            m.respuestaModo = r.optString("modo");
            m.respuestaFecha = r.optString("fecha");
            m.respuestaTexto = r.optString("texto");
        }
        m.json = o.toString();
        return m;
    }

    public boolean esUrgente() {
        return "ALTA".equals(urgencia) && !respondido;
    }

    public boolean contactoEsEmail() {
        return contacto != null && contacto.contains("@");
    }

    /** "Respondido por email (modo prueba) el 05/12 18:42" */
    public String descripcionRespuesta() {
        String canal = "whatsapp".equals(respuestaCanal) ? "por WhatsApp" : "por email";
        String modo = "prueba".equals(respuestaModo) ? " (modo prueba: no se envió de verdad)" : "";
        return "✓ Respondido " + canal + modo + " · " + fechaCorta(respuestaFecha);
    }

    public String fechaCorta() {
        return fechaCorta(fecha);
    }

    /** "2026-12-05T18:42:10.123+01:00" → "05/12 18:42" */
    static String fechaCorta(String iso) {
        if (iso == null || iso.length() < 16) return "";
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + " " + iso.substring(11, 16);
    }
}
