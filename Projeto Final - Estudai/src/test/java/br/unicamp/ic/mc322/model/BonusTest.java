package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.exceptions.NotaInvalidaException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class BonusTest {

    @Test
    void bonusSemAlvoAplicaNaNotaFinal() throws Exception {
        Bonus b = new Bonus(1.5, null);
        assertTrue(b.aplicaNaNotaFinal());
        assertEquals(1.5, b.getValor(), 0.001);
    }

    @Test
    void bonusComAlvoAplicaNaAvaliacao() throws Exception {
        Disciplina d = new Disciplina("MC322", "POO", "Marcelo", 4);
        Prova p1 = new Prova("Prova 1", LocalDate.of(2026, 10, 1), Prioridade.MEDIA, d, "P1", 50, "");
        Bonus b = new Bonus(1, p1);

        assertFalse(b.aplicaNaNotaFinal());
        assertSame(p1, b.getAlvo());
    }

    @Test
    void recusaBonusZeroNegativoOuMaiorQueDez() {
        assertThrows(NotaInvalidaException.class, () -> new Bonus(0, null));
        assertThrows(NotaInvalidaException.class, () -> new Bonus(-1, null));
        assertThrows(NotaInvalidaException.class, () -> new Bonus(10.5, null));
    }

    @Test
    void disciplinaRecusaBonusParaAvaliacaoDeOutraDisciplina() throws Exception {
        Disciplina poo = new Disciplina("MC322", "POO", "Marcelo", 4);
        Disciplina calc = new Disciplina("MA111", "Cálculo", "Ana", 6);
        Prova provaDeCalculo = new Prova("P1", LocalDate.of(2026, 10, 1), Prioridade.MEDIA, calc, "P1", 50, "");
        calc.adicionarAtividade(provaDeCalculo);

        assertThrows(NotaInvalidaException.class, () -> poo.adicionarBonus(1, provaDeCalculo));
    }
}
