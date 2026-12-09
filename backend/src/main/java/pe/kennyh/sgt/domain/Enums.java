package pe.kennyh.sgt.domain;

/**
 * Catálogos del dominio. Se agrupan en una sola clase para mantener el modelo compacto.
 */
public final class Enums {

    private Enums() {
    }

    public enum Rol { ADMIN, ANALISTA }

    public enum EstadoComercio { ACTIVO, SUSPENDIDO, BAJA }

    public enum EstadoTerminal { ACTIVO, INACTIVO, MANTENIMIENTO }

    public enum MarcaTarjeta { VISA, MASTERCARD, AMEX, DINERS }

    public enum TipoTransaccion { VENTA, ANULACION, DEVOLUCION }

    public enum EstadoTransaccion { APROBADA, DENEGADA, PENDIENTE, REVERSADA }

    public enum Moneda { PEN, USD }

    public enum TipoIncidencia {
        TRANSACCION_DENEGADA, DOBLE_COBRO, TERMINAL_SIN_CONEXION, CONCILIACION, OTRO
    }

    public enum PrioridadIncidencia { BAJA, MEDIA, ALTA, CRITICA }

    public enum EstadoIncidencia {
        ABIERTA, EN_PROCESO, ESCALADA, RESUELTA, CERRADA;

        /** Reglas de transición del flujo de atención de incidencias. */
        public boolean puedeCambiarA(EstadoIncidencia destino) {
            return switch (this) {
                case ABIERTA -> destino == EN_PROCESO || destino == ESCALADA || destino == RESUELTA;
                case EN_PROCESO -> destino == ESCALADA || destino == RESUELTA;
                case ESCALADA -> destino == EN_PROCESO || destino == RESUELTA;
                case RESUELTA -> destino == CERRADA || destino == EN_PROCESO;
                case CERRADA -> false;
            };
        }
    }
}
