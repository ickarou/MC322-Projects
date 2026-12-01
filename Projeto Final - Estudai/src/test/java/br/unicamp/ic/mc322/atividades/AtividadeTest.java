package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.exceptions.PrazoInvalidoException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.StatusAtividade;
import br.unicamp.ic.mc322.notificacoes.Notificacao;
import br.unicamp.ic.mc322.notificacoes.NotificacaoAtraso;
import br.unicamp.ic.mc322.notificacoes.NotificacaoPrazoProximo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comportamento comum a todas as atividades (classe abstrata Atividade):
 * dados básicos, status calculado pelo prazo e notificações.
 * Usa uma Leitura como exemplo concreto.
 */
class AtividadeTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 12, 1);

    private Disciplina disciplina;
    private Leitura leitura;

    @BeforeEach
    void preparar() throws Exception {
        disciplina = new Disciplina("MC322", "POO", "Marcelo", 4);
        leitura = new Leitura("Capítulo 1", PRAZO, Prioridade.ALTA, disciplina, 20, 0);
    }

    @Test
    void criaAtividadeComOsDadosBasicos() {
        assertEquals("Capítulo 1", leitura.getTitulo());
        assertEquals(PRAZO, leitura.getPrazo());
        assertEquals(Prioridade.ALTA, leitura.getPrioridade());
        assertSame(disciplina, leitura.getDisciplina());
        assertNotNull(leitura.getId());
    }

    @Test
    void prioridadeNulaViraMedia() throws Exception {
        Leitura l = new Leitura("Cap. 2", PRAZO, null, disciplina, 10, 0);
        assertEquals(Prioridade.MEDIA, l.getPrioridade());
    }

    @Test
    void recusaAtividadeSemTitulo() {
        assertThrows(DadoInvalidoException.class, () -> new Leitura(" ", PRAZO, Prioridade.MEDIA, disciplina, 10, 0));
    }

    @Test
    void recusaAtividadeSemPrazo() {
        assertThrows(PrazoInvalidoException.class, () -> new Leitura("Cap.", null, Prioridade.MEDIA, disciplina, 10, 0));
    }

    @Test
    void recusaAtividadeSemDisciplina() {
        assertThrows(DadoInvalidoException.class, () -> new Leitura("Cap.", PRAZO, Prioridade.MEDIA, null, 10, 0));
    }

    @Test
    void validarPrazoNovoRecusaDataNoPassado() {
        LocalDate hoje = LocalDate.of(2026, 11, 20);
        assertThrows(PrazoInvalidoException.class,
                () -> Atividade.validarPrazoNovo(LocalDate.of(2026, 11, 19), hoje));
        assertDoesNotThrow(() -> Atividade.validarPrazoNovo(hoje, hoje));
    }

    @Test
    void editaDadosBasicos() throws Exception {
        LocalDate hoje = LocalDate.of(2026, 11, 20);
        leitura.editarDadosBasicos("Capítulo 2", PRAZO.plusDays(3), Prioridade.BAIXA, hoje);
        assertEquals("Capítulo 2", leitura.getTitulo());
        assertEquals(PRAZO.plusDays(3), leitura.getPrazo());
        assertEquals(Prioridade.BAIXA, leitura.getPrioridade());
    }

    @Test
    void mudarOPrazoParaOPassadoEhRecusado() {
        // F15: ao mudar o prazo, vale a mesma regra do cadastro.
        LocalDate hoje = LocalDate.of(2026, 11, 20);
        assertThrows(PrazoInvalidoException.class,
                () -> leitura.editarDadosBasicos("Capítulo 2", LocalDate.of(2026, 11, 10), Prioridade.BAIXA, hoje));
        assertEquals("Capítulo 1", leitura.getTitulo());   // nada mudou
        assertEquals(PRAZO, leitura.getPrazo());
    }

    @Test
    void manterUmPrazoQueJaPassouContinuaPermitido() throws Exception {
        // Corrigir só o título de uma atividade antiga não pode ser bloqueado pela regra do prazo.
        LocalDate depoisDoPrazo = PRAZO.plusDays(10);
        leitura.editarDadosBasicos("Capítulo 1 (revisado)", PRAZO, Prioridade.ALTA, depoisDoPrazo);
        assertEquals("Capítulo 1 (revisado)", leitura.getTitulo());
    }

    // ------------------------------------------------------------------ status

    @Test
    void statusPendenteAntesDoPrazoSemProgresso() {
        assertEquals(StatusAtividade.PENDENTE, leitura.getStatus(LocalDate.of(2026, 11, 20)));
    }

    @Test
    void statusEmAndamentoQuandoHaProgresso() throws Exception {
        leitura.atualizarPaginasLidas(5);
        assertEquals(StatusAtividade.EM_ANDAMENTO, leitura.getStatus(LocalDate.of(2026, 11, 20)));
    }

    @Test
    void statusAtrasadaDepoisDoPrazo() {
        assertEquals(StatusAtividade.ATRASADA, leitura.getStatus(LocalDate.of(2026, 12, 2)));
    }

    @Test
    void concluirEReabrirAlteramOStatus() {
        LocalDate depoisDoPrazo = LocalDate.of(2026, 12, 5);

        leitura.concluir();
        assertEquals(StatusAtividade.CONCLUIDA, leitura.getStatus(depoisDoPrazo));
        assertEquals(1.0, leitura.calcularProgresso(), 0.001);

        leitura.reabrir();
        assertEquals(StatusAtividade.ATRASADA, leitura.getStatus(depoisDoPrazo));
    }

    // ------------------------------------------------------------------ notificações

    @Test
    void prazoProximoGeraAviso() {
        List<Notificacao> avisos = leitura.gerarNotificacoes(LocalDate.of(2026, 11, 29), LocalTime.NOON, 3);
        assertEquals(1, avisos.size());
        assertInstanceOf(NotificacaoPrazoProximo.class, avisos.get(0));
    }

    @Test
    void prazoDistanteNaoGeraAviso() {
        List<Notificacao> avisos = leitura.gerarNotificacoes(LocalDate.of(2026, 11, 1), LocalTime.NOON, 3);
        assertTrue(avisos.isEmpty());
    }

    @Test
    void prazoVencidoGeraAvisoDeAtraso() {
        List<Notificacao> avisos = leitura.gerarNotificacoes(LocalDate.of(2026, 12, 3), LocalTime.NOON, 3);
        assertEquals(1, avisos.size());
        assertInstanceOf(NotificacaoAtraso.class, avisos.get(0));
    }

    @Test
    void atividadeConcluidaNaoGeraAviso() {
        leitura.concluir();
        assertTrue(leitura.gerarNotificacoes(LocalDate.of(2026, 12, 3), LocalTime.NOON, 3).isEmpty());
    }

    // ------------------------------------------------------------------ persistência

    @Test
    void linhaCsvGuardaTipoEStatusDecididoPeloUsuario() {
        String[] campos = leitura.toCSV().split(";");
        assertEquals(leitura.getId(), campos[0]);
        assertEquals("LEITURA", campos[1]);
        assertEquals("PENDENTE", campos[5]);

        leitura.concluir();
        assertEquals("CONCLUIDA", leitura.toCSV().split(";")[5]);
    }

    @Test
    void restaurarRecusaIdVazio() {
        assertThrows(IllegalArgumentException.class, () -> leitura.restaurar("", false));
    }
}
