package pe.kennyh.sgt.domain;

import org.junit.jupiter.api.Test;
import pe.kennyh.sgt.domain.Enums.EstadoIncidencia;
import pe.kennyh.sgt.domain.Enums.PrioridadIncidencia;
import pe.kennyh.sgt.domain.Enums.TipoIncidencia;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class IncidenciaTest {

    private Incidencia nueva() {
        Comercio c = new Comercio("20601234561", "Empresa S.A.C.", "Tienda", "5411", "Lima", LocalDate.now());
        return new Incidencia(c, null, TipoIncidencia.OTRO, PrioridadIncidencia.BAJA, "Título", "Detalle", "tester");
    }

    @Test
    void flujoCompletoHastaCierre() {
        Incidencia i = nueva();
        i.cambiarEstado(EstadoIncidencia.EN_PROCESO, null);
        i.cambiarEstado(EstadoIncidencia.RESUELTA, "Se reinició el terminal");
        i.cambiarEstado(EstadoIncidencia.CERRADA, null);

        assertEquals(EstadoIncidencia.CERRADA, i.getEstado());
        assertEquals("Se reinició el terminal", i.getSolucion());
        assertNotNull(i.getFechaCierre());
    }

    @Test
    void resolverExigeSolucion() {
        Incidencia i = nueva();
        assertThrows(IllegalStateException.class, () -> i.cambiarEstado(EstadoIncidencia.RESUELTA, "  "));
        assertEquals(EstadoIncidencia.ABIERTA, i.getEstado());
    }

    @Test
    void noSePuedeCerrarSinResolver() {
        Incidencia i = nueva();
        assertThrows(IllegalStateException.class, () -> i.cambiarEstado(EstadoIncidencia.CERRADA, null));
    }

    @Test
    void unaIncidenciaCerradaNoSeReabre() {
        Incidencia i = nueva();
        i.cambiarEstado(EstadoIncidencia.RESUELTA, "ok");
        i.cambiarEstado(EstadoIncidencia.CERRADA, null);
        assertThrows(IllegalStateException.class, () -> i.cambiarEstado(EstadoIncidencia.EN_PROCESO, null));
    }
}
