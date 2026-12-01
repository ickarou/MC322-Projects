package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class HorarioAulaTest {

    private HorarioAula aula(DiaSemana dia, int ini, int fim) throws DadoInvalidoException {
        return new HorarioAula(dia, LocalTime.of(ini, 0), LocalTime.of(fim, 0), "CB01");
    }

    @Test
    void criaHorarioValido() throws Exception {
        HorarioAula h = aula(DiaSemana.SEGUNDA, 10, 12);
        assertEquals(DiaSemana.SEGUNDA, h.getDiaSemana());
        assertEquals(LocalTime.of(10, 0), h.getHoraInicio());
        assertEquals("CB01", h.getSala());
    }

    @Test
    void recusaAulaQueTerminaAntesDeComecar() {
        assertThrows(DadoInvalidoException.class, () -> aula(DiaSemana.SEGUNDA, 12, 10));
    }

    @Test
    void recusaDiaNulo() {
        assertThrows(DadoInvalidoException.class,
                () -> new HorarioAula(null, LocalTime.of(10, 0), LocalTime.of(12, 0), ""));
    }

    @Test
    void horariosSobrepostosNoMesmoDiaConflitam() throws Exception {
        assertTrue(aula(DiaSemana.TERCA, 10, 12).conflitaCom(aula(DiaSemana.TERCA, 11, 13)));
    }

    @Test
    void horariosEncostadosNaoConflitam() throws Exception {
        assertFalse(aula(DiaSemana.TERCA, 10, 12).conflitaCom(aula(DiaSemana.TERCA, 12, 14)));
    }

    @Test
    void diasDiferentesNaoConflitam() throws Exception {
        assertFalse(aula(DiaSemana.TERCA, 10, 12).conflitaCom(aula(DiaSemana.QUARTA, 10, 12)));
    }

    @Test
    void ordenaPorDiaDepoisPorHora() throws Exception {
        assertTrue(aula(DiaSemana.SEGUNDA, 14, 16).compareTo(aula(DiaSemana.TERCA, 8, 10)) < 0);
        assertTrue(aula(DiaSemana.SEGUNDA, 14, 16).compareTo(aula(DiaSemana.SEGUNDA, 8, 10)) > 0);
    }
}
