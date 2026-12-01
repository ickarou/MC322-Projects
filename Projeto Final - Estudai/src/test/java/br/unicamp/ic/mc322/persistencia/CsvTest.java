package br.unicamp.ic.mc322.persistencia;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** Testes do utilitário que monta e separa linhas CSV. */
class CsvTest {

    @Test
    void juntaCamposComPontoEVirgula() {
        assertEquals("MC322;4;true", Csv.juntar("MC322", 4, true));
    }

    @Test
    void campoNuloViraVazio() {
        assertEquals("a;;b", Csv.juntar("a", null, "b"));
    }

    @Test
    void separarDesfazOJuntar() {
        String[] campos = Csv.separar(Csv.juntar("MC322", "POO", "4"));
        assertArrayEquals(new String[]{"MC322", "POO", "4"}, campos);
    }

    @Test
    void caracteresEspeciaisSobrevivemAIdaEVolta() {
        String texto = "a;b \\ c\nnova linha";
        String[] campos = Csv.separar(Csv.juntar(texto, "fim"));

        assertEquals(2, campos.length);
        assertEquals(texto, campos[0]);
        assertEquals("fim", campos[1]);
    }

    @Test
    void linhaComCamposVaziosNoFinal() {
        assertArrayEquals(new String[]{"a", "", ""}, Csv.separar("a;;"));
    }

    @Test
    void conversoesDeTexto() {
        assertEquals(LocalDate.of(2026, 9, 1), Csv.data("2026-09-01"));
        assertEquals(LocalTime.of(10, 30), Csv.hora("10:30"));
        assertEquals(7.5, Csv.numeroOuNulo("7.5"), 0.001);
    }

    @Test
    void campoVazioViraNulo() {
        assertNull(Csv.data(""));
        assertNull(Csv.hora(" "));
        assertNull(Csv.numeroOuNulo(null));
    }
}
