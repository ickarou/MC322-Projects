package br.unicamp.ic.mc322.notificacoes;

import java.time.LocalDate;

public class NotificacaoSugestaoTrancamento extends Notificacao {
    private final String nomeDisciplina;
    private final LocalDate dataLimiteTrancamento;

    public NotificacaoSugestaoTrancamento(String codigoDisciplina, String nomeDisciplina, LocalDate dataLimiteTrancamento) {
        super(codigoDisciplina, dataLimiteTrancamento, URGENCIA_SUGESTAO_TRANCAMENTO);
        this.nomeDisciplina = nomeDisciplina;
        this.dataLimiteTrancamento = dataLimiteTrancamento;
    }

    @Override
    public String gerarMensagem() {
        // Mensagem neutra, como definido na F43 da Atividade 2.
        return "Sua situação em " + nomeDisciplina + " indica reprovação. O prazo para trancamento termina em "
                + dataLimiteTrancamento.format(DATA) + ".";
    }

    @Override
    public String getTipoNotificacao() {
        return "Sugestão de trancamento";
    }
}
