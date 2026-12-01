package br.unicamp.ic.mc322.medias;

import br.unicamp.ic.mc322.atividades.Avaliavel;
import br.unicamp.ic.mc322.model.Bonus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes das regras de média prontas (Strategy): MediaAritmetica, MediaPonderada e MediaGeometrica,
 * e dos utilitários comuns da interface RegraMedia.
 * As avaliações são NotaSimulada, para não depender de Disciplina nem de datas.
 */
class RegrasMediaTest {

    private static final List<Bonus> SEM_BONUS = List.of();

    private static Avaliavel nota(String sigla, double peso, Double valor) {
        return new NotaSimulada(sigla, peso, valor);
    }

    // ------------------------------------------------------------------ geométrica (F27)

    @Test
    void geometricaEhARaizDoProdutoDasNotas() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 30, 4.0), nota("P2", 70, 9.0));
        assertEquals(6.0, new MediaGeometrica().calcularMedia(notas, SEM_BONUS), 0.001);   // √(4 × 9), pesos ignorados
    }

    @Test
    void geometricaComUmaNotaZeroDaZero() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 50, 10.0), nota("P2", 50, 0.0));
        assertEquals(0.0, new MediaGeometrica().calcularMedia(notas, SEM_BONUS), 0.001);
    }

    @Test
    void geometricaCalculaANotaNecessaria() throws Exception {
        // Com P1 = 4, a P2 precisa de 6,25 para a média chegar a 5 (√(4 × 6,25) = 5).
        List<Avaliavel> notas = List.of(nota("P1", 50, 4.0), nota("P2", 50, null));
        assertEquals(6.25, new MediaGeometrica().calcularNotaNecessaria(notas, SEM_BONUS, 5.0), 0.01);
    }

    @Test
    void geometricaSemAvaliacoesDaZero() throws Exception {
        assertEquals(0.0, new MediaGeometrica().calcularMedia(List.of(), SEM_BONUS), 0.001);
    }

    // ------------------------------------------------------------------ aritmética

    @Test
    void aritmeticaIgnoraOsPesos() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 10, 8.0), nota("P2", 90, 6.0));
        assertEquals(7.0, new MediaAritmetica().calcularMedia(notas, SEM_BONUS), 0.001);
    }

    @Test
    void avaliacaoSemNotaValeZero() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 50, 8.0), nota("P2", 50, null));
        assertEquals(4.0, new MediaAritmetica().calcularMedia(notas, SEM_BONUS), 0.001);
    }

    @Test
    void semAvaliacoesAMediaEhZero() throws Exception {
        assertEquals(0.0, new MediaAritmetica().calcularMedia(List.of(), SEM_BONUS), 0.001);
    }

    // ------------------------------------------------------------------ ponderada

    @Test
    void ponderadaUsaOsPesos() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 40, 10.0), nota("P2", 60, 5.0));
        // (10*40 + 5*60) / 100 = 7
        assertEquals(7.0, new MediaPonderada().calcularMedia(notas, SEM_BONUS), 0.001);
    }

    @Test
    void ponderadaSemPesosViraAritmetica() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 0, 10.0), nota("P2", 0, 4.0));
        assertEquals(7.0, new MediaPonderada().calcularMedia(notas, SEM_BONUS), 0.001);
    }

    // ------------------------------------------------------------------ bônus

    @Test
    void bonusComAlvoSomaSoNaquelaAvaliacao() throws Exception {
        Avaliavel p1 = nota("P1", 50, 6.0);
        Avaliavel p2 = nota("P2", 50, 6.0);
        List<Bonus> bonus = List.of(new Bonus(2, p1));

        // (8 + 6) / 2 = 7
        assertEquals(7.0, new MediaAritmetica().calcularMedia(List.of(p1, p2), bonus), 0.001);
    }

    @Test
    void mediaComBonusNuncaPassaDeDez() throws Exception {
        List<Bonus> bonus = List.of(new Bonus(3, null));
        assertEquals(10.0, new MediaAritmetica().calcularMedia(List.of(nota("P1", 100, 9.0)), bonus), 0.001);
    }

    // ------------------------------------------------------------------ exame e nota necessária

    @Test
    void quemPassaNoExameFicaComAMediaDeAprovacao() throws Exception {
        // (4 + 9) / 2 = 6,5, mas quem passa no exame fica com 5,0 (regra da Unicamp)
        assertEquals(5.0, new MediaAritmetica().calcularMediaFinalComExame(4, 9, 5), 0.001);
        assertEquals(6.0, new MediaPonderada().calcularMediaFinalComExame(4, 9, 6), 0.001);
    }

    @Test
    void quemNaoPassaNoExameFicaComAMediaEntreOsDois() throws Exception {
        assertEquals(4.0, new MediaAritmetica().calcularMediaFinalComExame(3, 5, 5), 0.001);
    }

    @Test
    void notaNecessariaParaAlcancarAMedia() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 50, 4.0), nota("P2", 50, null));
        // (4 + x) / 2 >= 5  =>  x = 6
        assertEquals(6.0, new MediaAritmetica().calcularNotaNecessaria(notas, SEM_BONUS, 5), 0.01);
    }

    @Test
    void notaNecessariaEhZeroQuandoAMediaJaFoiAlcancada() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 50, 10.0), nota("P2", 50, null));
        assertEquals(0.0, new MediaAritmetica().calcularNotaNecessaria(notas, SEM_BONUS, 5), 0.001);
    }

    @Test
    void notaNecessariaEhInfinitaQuandoNaoDaMais() throws Exception {
        List<Avaliavel> notas = List.of(nota("P1", 50, 0.0), nota("P2", 50, null));
        // Mesmo com 10 na P2, a média seria 5.
        double necessaria = new MediaAritmetica().calcularNotaNecessaria(notas, SEM_BONUS, 6);
        assertEquals(Double.POSITIVE_INFINITY, necessaria);
    }

    /** CalculoMedia é visível só no pacote medias, que é o pacote deste teste. */
    @Test
    void limitarMantemONumeroEntreZeroEDez() {
        assertEquals(10.0, CalculoMedia.limitar(12), 0.001);
        assertEquals(0.0, CalculoMedia.limitar(-1), 0.001);
        assertEquals(7.5, CalculoMedia.limitar(7.5), 0.001);
    }

    @Test
    void regrasSaoUsadasPelaInterface() throws Exception {
        // Strategy: o mesmo código calcula com qualquer regra.
        List<Avaliavel> notas = List.of(nota("P1", 20, 10.0), nota("P2", 80, 5.0));
        RegraMedia aritmetica = new MediaAritmetica();
        RegraMedia ponderada = new MediaPonderada();

        assertEquals(7.5, aritmetica.calcularMedia(notas, SEM_BONUS), 0.001);
        assertEquals(6.0, ponderada.calcularMedia(notas, SEM_BONUS), 0.001);
    }

    @Test
    void notaSimuladaSemNotaNaoEstaLancada() {
        assertFalse(nota("P1", 50, null).possuiNotaLancada());
        assertTrue(nota("P1", 50, 0.0).possuiNotaLancada());
    }
}
