package br.unicamp.ic.mc322.medias;

import br.unicamp.ic.mc322.atividades.Avaliavel;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.model.Bonus;

import java.util.List;

/**
 * Strategy do cálculo da média (F27). Cada disciplina usa uma regra, que pode ser trocada a qualquer momento.
 * Avaliação sem nota vale 0. Bônus com alvo somam na nota da avaliação; sem alvo, na média. Tudo limitado a 10.
 */
public interface RegraMedia {

    double calcularMedia(List<Avaliavel> avaliacoes, List<Bonus> bonus) throws FormulaInvalidaException;

    /**
     * F29. Padrão (regra da Unicamp): média entre a média do semestre e a nota do exame; quem passa
     * no exame fica com a média de aprovação (5,0), qualquer que seja a nota do exame.
     * Ex.: média 4 e exame 9 → (4 + 9) ÷ 2 = 6,5, mas a média final é 5,0. Média 3 e exame 5 → 4,0 (reprovado).
     * Lança FormulaInvalidaException se uma fórmula de exame personalizada não puder ser calculada.
     */
    default double calcularMediaFinalComExame(double media, double exame, double mediaAprovacao)
            throws FormulaInvalidaException {
        return Math.min(mediaAprovacao, CalculoMedia.limitar((media + exame) / 2));
    }

    /**
     * Nota que o aluno precisa tirar em cada avaliação ainda sem nota para chegar a "min".
     * 0 = já alcançou; Double.POSITIVE_INFINITY = impossível mesmo com 10 em tudo.
     */
    default double calcularNotaNecessaria(List<Avaliavel> avaliacoes, List<Bonus> bonus, double min)
            throws FormulaInvalidaException {
        return CalculoMedia.buscarNotaNecessaria(this, avaliacoes, bonus, min);
    }

    String getDescricaoRegra();
}
