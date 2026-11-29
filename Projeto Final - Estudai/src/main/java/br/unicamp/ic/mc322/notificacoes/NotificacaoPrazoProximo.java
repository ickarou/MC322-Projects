package br.unicamp.ic.mc322.notificacoes;

import java.time.LocalDate;

/**
 * Prazo chegando. A urgência sobe conforme o prazo se aproxima: 1 (3 dias ou mais), 2 (1 ou 2 dias), 3 (hoje).
 * A urgência faz parte da chave: se o usuário dispensar o aviso de "vence em 3 dias", o de
 * "vence amanhã" e o de "vence hoje" ainda aparecem.
 */
public class NotificacaoPrazoProximo extends Notificacao {
    private final String tituloAtividade;
    private final String nomeDisciplina;
    private final LocalDate prazo;
    private final int diasRestantes;

    public NotificacaoPrazoProximo(String idAtividade, String tituloAtividade, String nomeDisciplina,
                                   LocalDate prazo, int diasRestantes) {
        super(idAtividade + "#" + urgencia(diasRestantes), prazo, urgencia(diasRestantes));
        this.tituloAtividade = tituloAtividade;
        this.nomeDisciplina = nomeDisciplina;
        this.prazo = prazo;
        this.diasRestantes = diasRestantes;
    }

    private static int urgencia(int diasRestantes) {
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
