package com.claustro.asistente;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

/** Pruebas del "contrato" entre la app y n8n: qué se envía y cómo se lee lo que vuelve. */
public class ApiN8nTest {

    @Test
    public void construyeElMensajeQueEsperaN8n() throws Exception {
        JSONObject cuerpo = ApiN8n.construirMensaje("FALTA", "  Marta  ", "600111222", "Pablo", " No irá el jueves ");
        assertEquals("FALTA", cuerpo.getString("tipo"));
        assertEquals("Marta", cuerpo.getString("nombre"));
        assertEquals("No irá el jueves", cuerpo.getString("mensaje"));
        assertEquals("Pablo", cuerpo.getString("alumno"));
    }

    @Test
    public void leeLaRespuestaDeN8n() throws Exception {
        ApiN8n.Resultado r = ApiN8n.leerResultado("{\"ok\":true,\"referencia\":\"MSG-1\",\"categoria\":\"FALTA\","
                + "\"etiqueta\":\"Aviso de falta\",\"mensaje\":\"Hemos anotado la falta\"}");
        assertEquals("MSG-1", r.referencia);
        assertEquals("FALTA", r.categoria);
        assertEquals("Aviso de falta", r.etiqueta);
    }

    @Test
    public void leeLaBandeja() throws Exception {
        ApiN8n.Bandeja b = ApiN8n.leerBandeja("{\"ok\":true,\"total\":2,\"urgentes\":1,\"mensajes\":["
                + "{\"referencia\":\"MSG-2\",\"categoria\":\"QUEJA\",\"urgencia\":\"ALTA\",\"nombre\":\"Luis\","
                + "\"fecha\":\"2026-12-05T18:42:10.123+01:00\",\"respuesta_sugerida\":\"Lo sentimos\"},"
                + "{\"referencia\":\"MSG-1\",\"categoria\":\"FALTA\",\"urgencia\":\"MEDIA\",\"nombre\":\"Marta\"}]}");
        assertEquals(2, b.total);
        assertEquals(1, b.urgentes);
        MensajeRecibido primero = b.mensajes.get(0);
        assertTrue(primero.esUrgente());
        assertEquals("05/12 18:42", primero.fechaCorta());
        assertFalse(b.mensajes.get(1).esUrgente());
    }

    @Test
    public void bandejaVaciaSiNoHayMensajes() throws Exception {
        assertTrue(ApiN8n.leerBandeja("{\"ok\":true,\"total\":0,\"mensajes\":[]}").mensajes.isEmpty());
    }

    @Test
    public void usaElTextoDeErrorQueMandaN8n() {
        assertEquals("Clave de profesor incorrecta",
                ApiN8n.mensajeDeError(401, "{\"ok\":false,\"error\":\"Clave de profesor incorrecta\"}"));
        assertTrue(ApiN8n.mensajeDeError(404, "Not found").contains("404"));
    }

    @Test(expected = ApiN8n.ErrorApi.class)
    public void respuestaRotaDaError() throws Exception {
        ApiN8n.leerResultado("esto no es json");
    }
}
