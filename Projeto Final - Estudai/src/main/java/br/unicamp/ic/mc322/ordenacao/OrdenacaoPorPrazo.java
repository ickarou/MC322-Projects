package br.unicamp.ic.mc322.ordenacao;

import br.unicamp.ic.mc322.atividades.Atividade;

import java.util.Comparator;

/** Prazo mais próximo primeiro. */
public class OrdenacaoPorPrazo implements EstrategiaOrdenacaoAtividade {

    @Override
    public Comparator<Atividade> criterio() {
        return Comparator.comparing(Atividade::getPrazo);
    }

    @Override
    public String toString() {
        return "Prazo";
    }
}
