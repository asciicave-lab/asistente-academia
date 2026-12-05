package com.claustro.asistente;

/** Nombres y colores de las categorías que devuelve la IA. */
public final class Categorias {

    private Categorias() {}

    public static String nombre(String categoria) {
        switch (categoria) {
            case "FALTA": return "Falta";
            case "INFORMACION": return "Información";
            case "CLASE_PRUEBA": return "Clase de prueba";
            case "CAMBIO_HORARIO": return "Cambio de horario";
            case "QUEJA": return "Incidencia";
            default: return "Consulta";
        }
    }

    public static int color(String categoria) {
        switch (categoria) {
            case "FALTA": return R.color.cat_falta;
            case "INFORMACION": return R.color.cat_informacion;
            case "CLASE_PRUEBA": return R.color.cat_prueba;
            case "CAMBIO_HORARIO": return R.color.cat_horario;
            case "QUEJA": return R.color.cat_queja;
            default: return R.color.cat_otra;
        }
    }
}
