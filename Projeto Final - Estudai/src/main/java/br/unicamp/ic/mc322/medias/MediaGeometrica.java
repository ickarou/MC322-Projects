package br.unicamp.ic.mc322.medias;

import br.unicamp.ic.mc322.atividades.Avaliavel;
import br.unicamp.ic.mc322.model.Bonus;

import java.util.List;

/**
 * F27: raiz n-ésima do produto das notas, ex.: notas 4 e 9 dão √(4 × 9) = 6. Os pesos são ignorados.
 * Como numa multiplicação, uma nota 0 zera a média; por isso a geométrica pesa mais as notas baixas
 * do que a aritmética. Como nas outras regras, avaliação ainda sem nota vale 0.
 */
public class MediaGeometrica implements RegraMedia {

    @Override
    public double calcularMedia(List<Avaliavel> avaliacoes, List<Bonus> bonus) {
        if (avaliacoes.isEmpty()) {
            return CalculoMedia.aplicarBonusFinal(0, bonus);
        }
        double produto = 1;
        for (Avaliavel a : avaliacoes) {
            produto *= CalculoMedia.notaComBonus(a, bonus);
        }
        double media = Math.pow(produto, 1.0 / avaliacoes.size());
        return CalculoMedia.aplicarBonusFinal(media, bonus);
    }

    @Override
    public String getDescricaoRegra() {
        return "Média geométrica";
    }

    @Override
    public String toString() {
        return getDescricaoRegra();
    }
}
