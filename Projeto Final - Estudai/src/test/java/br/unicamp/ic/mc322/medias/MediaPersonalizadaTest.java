package br.unicamp.ic.mc322.medias;

import br.unicamp.ic.mc322.atividades.Avaliavel;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da média com fórmula livre escrita pelo usuário. */
class MediaPersonalizadaTest {

    private static final Set<String> SIGLAS = Set.of("P1", "P2", "T1");

    private static List<Avaliavel> notas(double p1, double p2, double t1) {
        return List.of(new NotaSimulada("P1", 0, p1), new NotaSimulada("P2", 0, p2), new NotaSimulada("T1", 0, t1));
    }

    @Test
    void calculaAMediaPelaFormula() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("(P1 + 2*P2) / 3", null, SIGLAS);
        // (4 + 2*7) / 3 = 6
        assertEquals(6.0, regra.calcularMedia(notas(4, 7, 0), List.of()), 0.001);
    }

    @Test
    void aceitaFuncoesNaFormula() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("0.8 * max(P1, P2) + 0.2 * T1", null, SIGLAS);
        // 0.8 * 9 + 0.2 * 5 = 8.2
        assertEquals(8.2, regra.calcularMedia(notas(3, 9, 5), List.of()), 0.001);
    }

    @Test
    void resultadoDaFormulaEhLimitadoADez() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("P1 + P2", null, SIGLAS);
        assertEquals(10.0, regra.calcularMedia(notas(8, 8, 0), List.of()), 0.001);
    }

    @Test
    void recusaSiglaQueNaoExisteNaDisciplina() {
        assertThrows(FormulaInvalidaException.class, () -> new MediaPersonalizada("(P1 + P3) / 2", null, SIGLAS));
    }

    @Test
    void recusaFormulaComErroDeSintaxe() {
        assertThrows(FormulaInvalidaException.class, () -> new MediaPersonalizada("(P1 + P2", null, SIGLAS));
    }

    @Test
    void divisaoPorZeroLancaExcecaoNoCalculo() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("P1 / (P2 - P2)", null, SIGLAS);
        assertThrows(FormulaInvalidaException.class, () -> regra.calcularMedia(notas(5, 5, 5), List.of()));
    }

    @Test
    void usaAFormulaDeExameQuandoInformada() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("P1", "max(MEDIA, EXAME)", SIGLAS);
        assertEquals(8.0, regra.calcularMediaFinalComExame(4, 8, 5), 0.001);   // a fórmula do professor não é limitada a 5
        assertEquals("max(MEDIA, EXAME)", regra.getFormulaExame());
    }

    @Test
    void semFormulaDeExameUsaARegraPadrao() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("P1", null, SIGLAS);
        assertEquals(5.0, regra.calcularMediaFinalComExame(4, 8, 5), 0.001);   // passou: fica com 5
        assertEquals(4.5, regra.calcularMediaFinalComExame(4, 5, 5), 0.001);   // não passou: (4 + 5) / 2
    }

    @Test
    void formulaDeExameComMinimoReproduzARegraDaUnicamp() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("P1", "min(5, (MEDIA + EXAME) / 2)", SIGLAS);
        assertEquals(5.0, regra.calcularMediaFinalComExame(4, 10, 5), 0.001);
        assertEquals(4.0, regra.calcularMediaFinalComExame(3, 5, 5), 0.001);
    }

    @Test
    void formulaDeExameSoAceitaMediaEExame() {
        assertThrows(FormulaInvalidaException.class, () -> new MediaPersonalizada("P1", "(MEDIA + P1) / 2", SIGLAS));
    }

    @Test
    void formulaDeExamePrecisaUsarOExame() {
        assertThrows(FormulaInvalidaException.class, () -> new MediaPersonalizada("P1", "MEDIA * 1", SIGLAS));
    }

    @Test
    void formulaPrecisaUsarAlgumaAvaliacao() {
        assertThrows(FormulaInvalidaException.class, () -> new MediaPersonalizada("2 + 3", null, SIGLAS));
    }

    @Test
    void zeroDivididoPorZeroValeZero() throws Exception {
        // Fórmula tipo média harmônica: sem notas lançadas, 0/0 deve dar 0 e não erro.
        MediaPersonalizada regra = new MediaPersonalizada("2 * P1 * P2 / (P1 + P2)", null, SIGLAS);
        assertEquals(0.0, regra.calcularMedia(notas(0, 0, 0), List.of()), 0.001);
    }

    @Test
    void sabeQuaisSiglasAFormulaUsa() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("(P1 + T1) / 2", null, SIGLAS);
        assertTrue(regra.usaSigla("p1"));
        assertFalse(regra.usaSigla("P2"));
    }

    @Test
    void calculaNotaNecessariaComFormula() throws Exception {
        MediaPersonalizada regra = new MediaPersonalizada("(P1 + P2) / 2", null, Set.of("P1", "P2"));
        List<Avaliavel> avaliacoes = List.of(new NotaSimulada("P1", 0, 3.0), new NotaSimulada("P2", 0, null));
        // (3 + x) / 2 >= 5  =>  x = 7
        assertEquals(7.0, regra.calcularNotaNecessaria(avaliacoes, List.of(), 5), 0.01);
    }
}
