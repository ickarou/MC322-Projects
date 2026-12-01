package br.unicamp.ic.mc322.ordenacao;

import br.unicamp.ic.mc322.atividades.Atividade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Strategy de ordenação da lista de atividades (F21). Cada estratégia só diz o seu critério;
 * a ordenação em si é igual para todas e fica aqui.
 */
public interface EstrategiaOrdenacaoAtividade {

    /** Critério próprio da estratégia (prazo, prioridade, disciplina...). */
    Comparator<Atividade> criterio();

    /**
     * Devolve uma lista nova, sem alterar a original. As atividades encerradas (concluídas, com nota
     * ou com todas as páginas lidas) vão para o fim, para o que ainda falta fazer aparecer primeiro.
     * Dentro de cada grupo vale o critério da estratégia; empates terminam pelo título.
     */
    default List<Atividade> ordenar(List<Atividade> atividades) {
        List<Atividade> copia = new ArrayList<>(atividades);
        copia.sort(Comparator.comparing(Atividade::estaEncerrada)
                .thenComparing(criterio())
                .thenComparing(Atividade::getTitulo));
        return copia;
    }
}
