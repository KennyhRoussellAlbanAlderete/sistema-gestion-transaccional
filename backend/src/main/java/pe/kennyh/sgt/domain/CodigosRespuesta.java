package pe.kennyh.sgt.domain;

import java.util.Map;

/**
 * Códigos de respuesta ISO 8583 más frecuentes en la atención de incidencias.
 */
public final class CodigosRespuesta {

    private static final Map<String, String> DESCRIPCIONES = Map.ofEntries(
            Map.entry("00", "Aprobada"),
            Map.entry("05", "No autorizada"),
            Map.entry("14", "Tarjeta inválida"),
            Map.entry("41", "Tarjeta perdida"),
            Map.entry("43", "Tarjeta robada"),
            Map.entry("51", "Fondos insuficientes"),
            Map.entry("54", "Tarjeta vencida"),
            Map.entry("55", "PIN incorrecto"),
            Map.entry("61", "Excede límite de monto"),
            Map.entry("91", "Emisor no disponible"),
            Map.entry("96", "Error del sistema"));

    private CodigosRespuesta() {
    }

    public static String descripcion(String codigo) {
        return DESCRIPCIONES.getOrDefault(codigo, "Código no catalogado");
    }

    public static boolean esAprobada(String codigo) {
        return "00".equals(codigo);
    }
}
