package br.unicamp.ic.mc322.medias.formula;

import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Testes do parser de fórmulas e da árvore de expressões (Interpreter + Composite). */
class ParserDeFormulaTest {

    private ParserDeFormula parser;

    @BeforeEach
    void preparar() {
        parser = new ParserDeFormula();
    }

    private double calcular(String formula, Map<String, Double> valores) throws FormulaInvalidaException {
        return parser.interpretar(formula).avaliar(valores);
    }

    private double calcular(String formula) throws FormulaInvalidaException {
        return calcular(formula, Map.of());
    }

    // ------------------------------------------------------------------ contas

    @Test
    void multiplicacaoTemPrecedenciaSobreSoma() throws Exception {
        assertEquals(14.0, calcular("2 + 3 * 4"), 0.001);
    }

    @Test
    void parentesesMudamAOrdem() throws Exception {
        assertEquals(20.0, calcular("(2 + 3) * 4"), 0.001);
    }

    @Test
    void subtracaoEDivisaoSaoDaEsquerdaParaADireita() throws Exception {
        assertEquals(3.0, calcular("10 - 4 - 3"), 0.001);
        assertEquals(2.5, calcular("20 / 4 / 2"), 0.001);
    }

    @Test
    void potenciaElevaAoQuadrado() throws Exception {
        assertEquals(49.0, calcular("P1^2", Map.of("P1", 7.0)), 0.001);
        assertEquals(3.0, calcular("9 ^ 0.5"), 0.001);   // expoente 0.5 = raiz quadrada
    }

    @Test
    void potenciaTemPrecedenciaSobreMultiplicacao() throws Exception {
        assertEquals(18.0, calcular("2 * 3^2"), 0.001);
        assertEquals(36.0, calcular("(2 * 3)^2"), 0.001);
        assertEquals(512.0, calcular("2^3^2"), 0.001);   // 2^(3^2), como na matemática
    }

    @Test
    void potenciaSemResultadoLancaExcecaoNoCalculo() throws Exception {
        Expressao e = parser.interpretar("(P1 - 5)^0.5");   // raiz de número negativo quando P1 < 5
        assertEquals(1.0, e.avaliar(Map.of("P1", 6.0)), 0.001);
        assertThrows(FormulaInvalidaException.class, () -> e.avaliar(Map.of("P1", 1.0)));
    }

    @Test
    void potenciaIncompletaEhErroDeSintaxe() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("P1^"));
    }

    @Test
    void aceitaSinalDeMenosNaFrente() throws Exception {
        assertEquals(6.0, calcular("-4 + 10"), 0.001);
    }

    @Test
    void aceitaNumerosDecimais() throws Exception {
        assertEquals(0.75, calcular("1.5 * .5"), 0.001);
    }

    @Test
    void usaOValorDasSiglas() throws Exception {
        assertEquals(7.0, calcular("(P1 + P2) / 2", Map.of("P1", 6.0, "P2", 8.0)), 0.001);
    }

    @Test
    void siglaEmMinusculaViraMaiuscula() throws Exception {
        assertEquals(6.0, calcular("p1", Map.of("P1", 6.0)), 0.001);
    }

    // ------------------------------------------------------------------ funções

    @Test
    void funcoesMinMaxEMedia() throws Exception {
        Map<String, Double> v = Map.of("P1", 4.0, "P2", 9.0, "P3", 8.0);
        assertEquals(4.0, calcular("min(P1, P2, P3)", v), 0.001);
        assertEquals(9.0, calcular("MAX(P1, P2, P3)", v), 0.001);
        assertEquals(7.0, calcular("media(P1, P2, P3)", v), 0.001);
    }

    @Test
    void funcoesPodemSerAninhadas() throws Exception {
        Map<String, Double> v = Map.of("P1", 4.0, "P2", 9.0, "T1", 6.0);
        assertEquals(7.5, calcular("(max(P1, P2) + T1) / 2", v), 0.001);
    }

    @Test
    void listaAsSiglasUsadas() throws Exception {
        Expressao e = parser.interpretar("P1 + max(T1, 2 * P2) / 3");
        assertEquals(Set.of("P1", "T1", "P2"), e.getVariaveis());
    }

    // ------------------------------------------------------------------ erros

    @Test
    void formulaVaziaEhInvalida() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("   "));
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar(null));
    }

    @Test
    void formulaIncompletaEhInvalida() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("P1 +"));
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("(P1 + P2"));
    }

    @Test
    void caractereDesconhecidoEhInvalido() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("P1 $ P2"));
    }

    @Test
    void numeroMalEscritoEhInvalido() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("1..2 + P1"));
    }

    @Test
    void funcaoDesconhecidaEhInvalida() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("soma(P1, P2)"));
    }

    @Test
    void siglaSemValorLancaExcecaoAoCalcular() throws Exception {
        Expressao e = parser.interpretar("P1 + P2");
        assertThrows(FormulaInvalidaException.class, () -> e.avaliar(Map.of("P1", 5.0)));
    }

    @Test
    void divisaoPorZeroEscritaNaFormulaEhRecusadaAoInterpretar() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("P1 / 0"));
    }

    @Test
    void divisaoPorZeroNoCalculoLancaExcecao() throws Exception {
        Expressao e = parser.interpretar("P1 / P2");
        assertThrows(FormulaInvalidaException.class, () -> e.avaliar(Map.of("P1", 5.0, "P2", 0.0)));
        assertEquals(0.0, e.avaliar(Map.of("P1", 0.0, "P2", 0.0)), 0.001);   // 0/0 vale 0
    }

    @Test
    void virgulaDecimalEhRecusada() {
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("0,4 * P1"));
        assertThrows(FormulaInvalidaException.class, () -> parser.interpretar("P1, P2"));
    }

    @Test
    void virgulaComEspacoSeparaArgumentos() throws Exception {
        assertEquals(2.0, calcular("max(1, 2)"), 0.001);
    }

    // ------------------------------------------------------------------ nós montados à mão

    @Test
    void arvoreMontadaDiretamente() throws Exception {
        Expressao soma = new OperacaoBinaria('+', new Variavel("p1"), new Numero(2));
        Expressao maximo = new Funcao("max", List.of(soma, new Numero(5)));

        assertEquals(8.0, maximo.avaliar(Map.of("P1", 6.0)), 0.001);
        assertEquals(5.0, maximo.avaliar(Map.of("P1", 1.0)), 0.001);
    }

    @Test
    void funcaoSemArgumentosEhInvalida() {
        assertThrows(FormulaInvalidaException.class, () -> new Funcao("max", List.of()));
    }

    @Test
    void operadorDesconhecidoEhRecusado() {
        assertThrows(IllegalArgumentException.class, () -> new OperacaoBinaria('%', new Numero(1), new Numero(2)));
    }
}
