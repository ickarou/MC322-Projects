package br.unicamp.ic.mc322.ordenacao;

import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testes das três estratégias de ordenação de atividades (padrão Strategy). */
class EstrategiasOrdenacaoTest {

    private Leitura calculoBaixaDia10;
    private Leitura pooAltaDia20;
    private Leitura pooMediaDia5;
    private List<Atividade> original;

    @BeforeEach
    void preparar() throws Exception {
        Disciplina poo = new Disciplina("MC322", "POO", "Marcelo", 4);
        Disciplina calculo = new Disciplina("MA111", "Cálculo", "Ana", 6);
        calculoBaixaDia10 = new Leitura("Limites", LocalDate.of(2026, 10, 10), Prioridade.BAIXA, calculo, 10, 0);
        pooAltaDia20 = new Leitura("Herança", LocalDate.of(2026, 10, 20), Prioridade.ALTA, poo, 10, 0);
        pooMediaDia5 = new Leitura("Classes", LocalDate.of(2026, 10, 5), Prioridade.MEDIA, poo, 10, 0);
        original = List.of(calculoBaixaDia10, pooAltaDia20, pooMediaDia5);
    }

    @Test
    void ordenaPorPrazoMaisProximo() {
        List<Atividade> r = new OrdenacaoPorPrazo().ordenar(original);
        assertEquals(List.of(pooMediaDia5, calculoBaixaDia10, pooAltaDia20), r);
    }

    @Test
    void ordenaPorPrioridadeMaisAlta() {
        List<Atividade> r = new OrdenacaoPorPrioridade().ordenar(original);
        assertEquals(List.of(pooAltaDia20, pooMediaDia5, calculoBaixaDia10), r);
    }

    @Test
    void ordenaPorDisciplinaEDepoisPorPrazo() {
        List<Atividade> r = new OrdenacaoPorDisciplina().ordenar(original);
        // "Cálculo" vem antes de "POO"; dentro de POO, o prazo mais próximo primeiro.
        assertEquals(List.of(calculoBaixaDia10, pooMediaDia5, pooAltaDia20), r);
    }

    @Test
    void atividadesEncerradasVaoParaOFim() {
        pooMediaDia5.concluir();   // a de prazo mais próximo já foi feita

        List<Atividade> r = new OrdenacaoPorPrazo().ordenar(original);

        assertEquals(List.of(calculoBaixaDia10, pooAltaDia20, pooMediaDia5), r);
    }

    @Test
    void disciplinaComAcentoFicaNaOrdemDoDicionario() throws Exception {
        Disciplina algebra = new Disciplina("MA327", "Álgebra Linear", "Rui", 4);
        Leitura deAlgebra = new Leitura("Matrizes", LocalDate.of(2026, 10, 30), Prioridade.MEDIA, algebra, 10, 0);
        List<Atividade> lista = List.of(pooAltaDia20, calculoBaixaDia10, deAlgebra);

        List<Atividade> r = new OrdenacaoPorDisciplina().ordenar(lista);

        // "Álgebra" antes de "Cálculo", antes de "POO" (e não no fim da lista, por causa do acento).
        assertEquals(List.of(deAlgebra, calculoBaixaDia10, pooAltaDia20), r);
    }

    @Test
    void ordenarNaoAlteraAListaOriginal() {
        List<Atividade> copia = new java.util.ArrayList<>(original);
        new OrdenacaoPorPrioridade().ordenar(copia);
        assertEquals(original, copia);
    }

    @Test
    void estrategiasSaoIntercambiaveis() {
        // Polimorfismo: o mesmo código usa qualquer estratégia.
        List<EstrategiaOrdenacaoAtividade> estrategias =
                List.of(new OrdenacaoPorPrazo(), new OrdenacaoPorPrioridade(), new OrdenacaoPorDisciplina());
        for (EstrategiaOrdenacaoAtividade e : estrategias) {
            assertEquals(3, e.ordenar(original).size());
        }
    }
}
