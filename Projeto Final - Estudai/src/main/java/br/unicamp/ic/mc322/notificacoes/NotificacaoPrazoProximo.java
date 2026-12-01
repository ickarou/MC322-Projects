package br.unicamp.ic.mc322.notificacoes;

import java.time.LocalDate;

/**
 * Prazo chegando. Na ordem de urgência (F44), fica abaixo de sugestão de trancamento, atraso e risco por
 * faltas; entre os avisos de prazo, o prazo mais próximo vem primeiro (desempate pela data).
 *
 * O aviso passa por três faixas: 3 dias ou mais, 1 ou 2 dias, e hoje. A faixa faz parte da chave:
 * se o usuário dispensar o aviso de "vence em 3 dias", o de "vence amanhã" e o de "vence hoje" ainda aparecem.
 */
public class NotificacaoPrazoProximo extends Notificacao {
    private final String tituloAtividade;
    private final String nomeDisciplina;
    private final LocalDate prazo;
    private final int diasRestantes;

    public NotificacaoPrazoProximo(String idAtividade, String tituloAtividade, String nomeDisciplina,
                                   LocalDate prazo, int diasRestantes) {
        super(idAtividade + "#" + faixa(diasRestantes), prazo, URGENCIA_PRAZO_PROXIMO);
        this.tituloAtividade = tituloAtividade;
        this.nomeDisciplina = nomeDisciplina;
        this.prazo = prazo;
        this.diasRestantes = diasRestantes;
    }

    /** 3 = vence hoje, 2 = em 1 ou 2 dias, 1 = em 3 dias ou mais. */
    static int faixa(int diasRestantes) {
        if (diasRestantes == 0) {
            return 3;
        }
        return diasRestantes <= 2 ? 2 : 1;
    }

    @Override
    public String gerarMensagem() {
        String quando = diasRestantes == 0 ? "hoje" : diasRestantes == 1 ? "amanhã" : "em " + diasRestantes + " dias";
        return tituloAtividade + " (" + nomeDisciplina + ") vence " + quando + " (" + prazo.format(DATA) + ").";
    }

    @Override
    public String getTipoNotificacao() {
        return "Prazo próximo";
    }
}
