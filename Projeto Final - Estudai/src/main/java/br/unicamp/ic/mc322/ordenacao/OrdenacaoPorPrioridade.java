package br.unicamp.ic.mc322.ordenacao;

import br.unicamp.ic.mc322.atividades.Atividade;

import java.util.Comparator;

/** Prioridade alta primeiro; empate decidido pelo prazo. */
public class OrdenacaoPorPrioridade implements EstrategiaOrdenacaoAtividade {

    @Override
    public Comparator<Atividade> criterio() {
        return Comparator.comparingInt((Atividade a) -> a.getPrioridade().getPeso()).reversed()
                .thenComparing(Atividade::getPrazo);
    }

    @Override
    public String toString() {
        return "Prioridade";
    }
}
