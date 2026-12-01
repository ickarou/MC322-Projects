package br.unicamp.ic.mc322.notificacoes;

import br.unicamp.ic.mc322.persistencia.PersistivelCSV;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Base das notificações (F43 a F45). As notificações não são guardadas: são geradas de novo
 * a partir dos dados sempre que a lista é pedida, então nunca ficam desatualizadas.
 *
 * A chave única (tipo + item + data) evita gerar a mesma notificação duas vezes e permite
 * lembrar quais o usuário já dispensou (só as chaves dispensadas são gravadas).
 */
public abstract class Notificacao implements Comparable<Notificacao>, PersistivelCSV {
    protected static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM");

    // F44: ordem de urgência definida na Atividade 2 (maior número = mais urgente).
    protected static final int URGENCIA_SUGESTAO_TRANCAMENTO = 5;
    protected static final int URGENCIA_ATRASO = 4;
    protected static final int URGENCIA_RISCO_FALTAS = 3;
    protected static final int URGENCIA_PRAZO_PROXIMO = 2;
    protected static final int URGENCIA_PROXIMA_AULA = 1;

    private final String chaveUnica;
    private final LocalDate dataReferencia;
    private final int nivelUrgencia;

    /**
     * @param itemRef  o que a notificação avisa (id da atividade, código da disciplina...)
     * @param data     data a que o aviso se refere (prazo, última falta, hoje...); usada na ordenação por data
     * @param urgencia uma das constantes URGENCIA_... (de 1, menos urgente, a 5, mais urgente)
     */
    protected Notificacao(String itemRef, LocalDate data, int urgencia) {
        this.chaveUnica = getClass().getSimpleName() + ":" + itemRef + ":" + data;
        this.dataReferencia = data;
        this.nivelUrgencia = urgencia;
    }

    public abstract String gerarMensagem();

    public abstract String getTipoNotificacao();

    public String getChaveUnica() {
        return chaveUnica;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public int getNivelUrgencia() {
        return nivelUrgencia;
    }

    /** F44: mais urgente primeiro; empate decidido pela data (mais antiga primeiro). */
    @Override
    public int compareTo(Notificacao outra) {
        int c = Integer.compare(outra.nivelUrgencia, nivelUrgencia);
        return c != 0 ? c : dataReferencia.compareTo(outra.dataReferencia);
    }

    /**
     * Duas notificações com a mesma chave são o mesmo aviso. Como os avisos são gerados de novo a cada
     * atualização, isso permite reconhecer o aviso "de antes" (por exemplo, para manter a seleção na tela).
     */
    @Override
    public boolean equals(Object outro) {
        return outro instanceof Notificacao n && chaveUnica.equals(n.chaveUnica);
    }

    @Override
    public int hashCode() {
        return chaveUnica.hashCode();
    }

    /** Só a chave é gravada (na lista das dispensadas). */
    @Override
    public String toCSV() {
        return chaveUnica;
    }

    @Override
    public String toString() {
        return getTipoNotificacao() + ": " + gerarMensagem();
    }
}
