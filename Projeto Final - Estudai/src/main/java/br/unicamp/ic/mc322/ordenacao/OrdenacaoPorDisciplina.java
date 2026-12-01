package br.unicamp.ic.mc322.ordenacao;

import br.unicamp.ic.mc322.atividades.Atividade;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

/** Agrupa por nome da disciplina, em ordem alfabética; dentro dela, prazo mais próximo primeiro. */
public class OrdenacaoPorDisciplina implements EstrategiaOrdenacaoAtividade {
    /**
     * Compara textos como num dicionário em português: "Álgebra" vem antes de "Cálculo", que vem
     * antes de "Computação". A comparação simples de String usa o código de cada letra, e as letras
     * acentuadas têm códigos maiores que o "z", então "Álgebra" iria para o fim da lista.
     */
    private static final Collator ALFABETICA = Collator.getInstance(Locale.forLanguageTag("pt-BR"));

    @Override
    public Comparator<Atividade> criterio() {
        return Comparator.comparing((Atividade a) -> a.getDisciplina().getNome(), ALFABETICA)
                .thenComparing(Atividade::getPrazo);
    }

    @Override
    public String toString() {
        return "Disciplina";
    }
}
