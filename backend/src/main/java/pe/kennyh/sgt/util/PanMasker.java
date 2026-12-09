package pe.kennyh.sgt.util;

/**
 * Enmascara números de tarjeta (PAN) conservando BIN (6) y últimos 4 dígitos, según PCI DSS.
 */
public final class PanMasker {

    private PanMasker() {
    }

    public static String mask(String pan) {
        if (pan == null) {
            throw new IllegalArgumentException("PAN requerido");
        }
        String digits = pan.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}")) {
            throw new IllegalArgumentException("PAN inválido");
        }
        int ocultos = digits.length() - 10;
        return digits.substring(0, 6) + "*".repeat(ocultos) + digits.substring(digits.length() - 4);
    }
}
