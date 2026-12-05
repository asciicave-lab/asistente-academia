package com.claustro.asistente;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Comunicación con n8n. La app no tiene servidor propio: n8n hace de "backend".
 *
 *  - POST {n8n}/webhook/academia/mensajes  → n8n clasifica el mensaje con IA, lo guarda y responde.
 *  - GET  {n8n}/webhook/academia/bandeja   → n8n devuelve los mensajes guardados (solo profesor).
 *
 * Todas las llamadas son bloqueantes: se ejecutan fuera del hilo principal (ver Tareas).
 */
public class ApiN8n {

    /** Error con un mensaje pensado para mostrárselo al usuario tal cual. */
    public static class ErrorApi extends Exception {
        public final int codigoHttp;

        public ErrorApi(String mensaje, int codigoHttp) {
            super(mensaje);
            this.codigoHttp = codigoHttp;
        }
    }

    /** Lo que n8n responde al enviar un mensaje. */
    public static class Resultado {
        public final String referencia;
        public final String categoria;
        public final String etiqueta;
        public final String mensaje;

        Resultado(String referencia, String categoria, String etiqueta, String mensaje) {
            this.referencia = referencia;
            this.categoria = categoria;
            this.etiqueta = etiqueta;
            this.mensaje = mensaje;
        }
    }

    /** Lo que n8n responde al enviar una respuesta: texto para el profesor, modo y hora (de Madrid). */
    public static class Confirmacion {
        public final String mensaje;
        public final String modo;
        public final String fecha;

        Confirmacion(String mensaje, String modo, String fecha) {
            this.mensaje = mensaje;
            this.modo = modo;
            this.fecha = fecha;
        }
    }

    /** La bandeja del profesor. */
    public static class Bandeja {
        public final int total;
        public final int pendientes;
        public final int urgentes;
        public final List<MensajeRecibido> mensajes;

        Bandeja(int total, int pendientes, int urgentes, List<MensajeRecibido> mensajes) {
            this.total = total;
            this.pendientes = pendientes;
            this.urgentes = urgentes;
            this.mensajes = mensajes;
        }
    }

    private final String urlBase;
    private final String claveApp;

    public ApiN8n(String urlBase, String claveApp) {
        this.urlBase = urlBase.replaceAll("/+$", "");
        this.claveApp = claveApp;
    }

    // ---------------------------------------------------------------- Peticiones

    public Resultado enviarMensaje(String tipo, String nombre, String contacto, String alumno, String mensaje)
            throws ErrorApi {
        String cuerpo = construirMensaje(tipo, nombre, contacto, alumno, mensaje).toString();
        String respuesta = llamar("POST", "/webhook/academia/mensajes", cuerpo, "X-App-Clave", claveApp);
        return leerResultado(respuesta);
    }

    public Bandeja obtenerBandeja(String claveProfesor) throws ErrorApi {
        String respuesta = llamar("GET", "/webhook/academia/bandeja", null, "X-Profesor-Clave", claveProfesor);
        return leerBandeja(respuesta);
    }

    /**
     * Envía (o marca como enviada) la respuesta del profesor.
     * canal "email": n8n la envía (en modo prueba solo la registra).
     * canal "whatsapp": el profesor ya la mandó desde su móvil; n8n solo la marca como respondida.
     */
    public Confirmacion enviarRespuesta(String claveProfesor, String referencia, String texto, String canal)
            throws ErrorApi {
        String cuerpo = construirRespuesta(referencia, texto, canal).toString();
        String respuesta = llamar("POST", "/webhook/academia/responder", cuerpo, "X-Profesor-Clave", claveProfesor);
        return leerConfirmacion(respuesta);
    }

    // ---------------------------------------------------------------- JSON (estático para poder probarlo)

    static JSONObject construirMensaje(String tipo, String nombre, String contacto, String alumno, String mensaje) {
        try {
            return new JSONObject()
                    .put("tipo", tipo)
                    .put("nombre", nombre.trim())
                    .put("contacto", contacto.trim())
                    .put("alumno", alumno.trim())
                    .put("mensaje", mensaje.trim());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static JSONObject construirRespuesta(String referencia, String texto, String canal) {
        try {
            return new JSONObject().put("referencia", referencia).put("texto", texto.trim()).put("canal", canal);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static Confirmacion leerConfirmacion(String json) throws ErrorApi {
        try {
            JSONObject o = new JSONObject(json);
            return new Confirmacion(o.getString("mensaje"), o.optString("modo"), o.optString("fecha"));
        } catch (JSONException e) {
            throw new ErrorApi("La respuesta del servidor no es válida", 0);
        }
    }

    static Resultado leerResultado(String json) throws ErrorApi {
        try {
            JSONObject o = new JSONObject(json);
            return new Resultado(o.getString("referencia"), o.getString("categoria"),
                    o.optString("etiqueta", "Consulta"), o.getString("mensaje"));
        } catch (JSONException e) {
            throw new ErrorApi("La respuesta del servidor no es válida", 0);
        }
    }

    static Bandeja leerBandeja(String json) throws ErrorApi {
        try {
            JSONObject o = new JSONObject(json);
            JSONArray lista = o.optJSONArray("mensajes");
            List<MensajeRecibido> mensajes = new ArrayList<>();
            if (lista != null) {
                for (int i = 0; i < lista.length(); i++) {
                    mensajes.add(MensajeRecibido.desdeJson(lista.getJSONObject(i)));
                }
            }
            int total = o.optInt("total", mensajes.size());
            return new Bandeja(total, o.optInt("pendientes", total), o.optInt("urgentes", 0), mensajes);
        } catch (JSONException e) {
            throw new ErrorApi("La respuesta del servidor no es válida", 0);
        }
    }

    /** n8n devuelve los errores como {"ok":false,"error":"..."}: se muestra ese texto. */
    static String mensajeDeError(int codigo, String cuerpo) {
        try {
            String error = new JSONObject(cuerpo).optString("error", "");
            if (!error.isEmpty()) return error;
        } catch (JSONException ignorado) {
            // cuerpo que no es JSON
        }
        if (codigo == 404) return "n8n no tiene activo el flujo de la academia (404). Revisa que esté publicado.";
        return "Error del servidor (" + codigo + ")";
    }

    // ---------------------------------------------------------------- HTTP

    private String llamar(String metodo, String ruta, String cuerpo, String cabeceraClave, String clave)
            throws ErrorApi {
        HttpURLConnection conexion = null;
        try {
            conexion = (HttpURLConnection) new URL(urlBase + ruta).openConnection();
            conexion.setRequestMethod(metodo);
            conexion.setConnectTimeout(8_000);
            conexion.setReadTimeout(45_000); // la IA puede tardar unos segundos
            conexion.setRequestProperty("Accept", "application/json");
            conexion.setRequestProperty(cabeceraClave, clave);
            if (cuerpo != null) {
                byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
                conexion.setDoOutput(true);
                conexion.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                conexion.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream salida = conexion.getOutputStream()) {
                    salida.write(bytes);
                }
            }
            int codigo = conexion.getResponseCode();
            String respuesta = leerTodo(codigo >= 400 ? conexion.getErrorStream() : conexion.getInputStream());
            if (codigo >= 400) {
                throw new ErrorApi(mensajeDeError(codigo, respuesta), codigo);
            }
            return respuesta;
        } catch (SocketTimeoutException e) {
            throw new ErrorApi("El servidor tarda demasiado en responder. Inténtalo de nuevo.", 0);
        } catch (IOException e) {
            throw new ErrorApi("No se puede conectar con " + urlBase
                    + ". Comprueba que n8n está encendido y que el móvil está en la misma red WiFi.", 0);
        } finally {
            if (conexion != null) conexion.disconnect();
        }
    }

    private static String leerTodo(InputStream entrada) throws IOException {
        if (entrada == null) return "";
        try (InputStream in = entrada; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) bytes.write(buffer, 0, leidos);
            return bytes.toString(StandardCharsets.UTF_8.name());
        }
    }
}
