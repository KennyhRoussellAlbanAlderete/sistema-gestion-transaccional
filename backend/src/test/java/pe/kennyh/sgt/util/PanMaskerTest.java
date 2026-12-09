package pe.kennyh.sgt.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PanMaskerTest {

    @Test
    void conservaBinYUltimosCuatro() {
        assertEquals("454545******1234", PanMasker.mask("4545451234561234"));
    }

    @Test
    void aceptaEspaciosYGuiones() {
        assertEquals("377777*****0005", PanMasker.mask("3777-777777-70005"));
    }

    @Test
    void rechazaValoresInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> PanMasker.mask("1234"));
        assertThrows(IllegalArgumentException.class, () -> PanMasker.mask("4545ABCD12341234"));
        assertThrows(IllegalArgumentException.class, () -> PanMasker.mask(null));
    }
}
