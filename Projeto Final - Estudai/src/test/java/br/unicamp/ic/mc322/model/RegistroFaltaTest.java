package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RegistroFaltaTest {

    @Test
    void criaFaltaValida() throws Exception {
        RegistroFalta f = new RegistroFalta(LocalDate.of(2026, 9, 1), 2);
        assertEquals(LocalDate.of(2026, 9, 1), f.getData());
        assertEquals(2, f.getNumeroAulas());
        assertNotNull(f.getId());
    }

    @Test
    void recusaFaltaSemData() {
        assertThrows(DadoInvalidoException.class, () -> new RegistroFalta(null, 2));
    }

    @Test
    void recusaNumeroDeAulasForaDoIntervalo() {
        LocalDate data = LocalDate.of(2026, 9, 1);
        assertThrows(DadoInvalidoException.class, () -> new RegistroFalta(data, 0));
        assertThrows(DadoInvalidoException.class, () -> new RegistroFalta(data, 13));
    }
}
