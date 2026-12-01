package br.unicamp.ic.mc322.model;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;

import static org.junit.jupiter.api.Assertions.*;

class DiaSemanaTest {

    @Test
    void converteDiaDoJava() {
        assertEquals(DiaSemana.SEGUNDA, DiaSemana.de(DayOfWeek.MONDAY));
        assertEquals(DiaSemana.SABADO, DiaSemana.de(DayOfWeek.SATURDAY));
    }

    @Test
    void domingoNaoTemAula() {
        assertNull(DiaSemana.de(DayOfWeek.SUNDAY));
    }
}
