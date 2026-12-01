package br.unicamp.ic.mc322.notificacoes;

import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.Semestre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testes das notificações geradas por uma Disciplina (interface GeradorDeNotificacoes). */
class GeracaoNotificacoesTest {

    /** Segunda-feira, antes do limite de trancamento. */
    private static final LocalDate HOJE = LocalDate.of(2026, 9, 7);

    private Disciplina disciplina;

    @BeforeEach
    void preparar() throws Exception {
        Semestre semestre = new Semestre(2026, 4, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 9, 30));
        disciplina = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
    }

    /** 16 horas-aula de falta (o limite é 15), em terças-feiras, que são dias de aula da disciplina. */
    private void faltarAlemDoLimite() throws Exception {
        disciplina.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        disciplina.registrarFalta(LocalDate.of(2026, 8, 25), 12);
        disciplina.registrarFalta(LocalDate.of(2026, 9, 1), 4);
    }

    private long contar(List<Notificacao> lista, Class<? extends Notificacao> tipo) {
        return lista.stream().filter(tipo::isInstance).count();
    }

    @Test
    void disciplinaSemNadaNaoGeraNotificacoes() {
        assertTrue(disciplina.gerarNotificacoes(HOJE, LocalTime.NOON, 3).isEmpty());
    }

    @Test
    void geraAvisoDasAtividadesDaDisciplina() throws Exception {
        disciplina.adicionarAtividade(new Leitura("Cap. 1", HOJE.plusDays(2), Prioridade.MEDIA, disciplina, 10, 0));

        List<Notificacao> lista = disciplina.gerarNotificacoes(HOJE, LocalTime.NOON, 3);

        assertEquals(1, contar(lista, NotificacaoPrazoProximo.class));
    }

    @Test
    void geraAvisoDaProximaAulaDoDia() throws Exception {
        DiaSemana diaDeHoje = DiaSemana.de(HOJE.getDayOfWeek());
        disciplina.adicionarHorario(new HorarioAula(diaDeHoje, LocalTime.of(14, 0), LocalTime.of(16, 0), "CB01"));

        assertEquals(1, contar(disciplina.gerarNotificacoes(HOJE, LocalTime.of(10, 0), 3), NotificacaoProximaAula.class));
        // Depois que a aula começou, não há mais aviso.
        assertEquals(0, contar(disciplina.gerarNotificacoes(HOJE, LocalTime.of(15, 0), 3), NotificacaoProximaAula.class));
    }

    @Test
    void muitasFaltasGeramRiscoESugestaoDeTrancamento() throws Exception {
        faltarAlemDoLimite();

        List<Notificacao> lista = disciplina.gerarNotificacoes(HOJE, LocalTime.NOON, 3);

        assertEquals(1, contar(lista, NotificacaoRiscoFaltas.class));
        assertEquals(1, contar(lista, NotificacaoSugestaoTrancamento.class));
    }

    @Test
    void depoisDoLimiteNaoSugereTrancamento() throws Exception {
        faltarAlemDoLimite();

        List<Notificacao> lista = disciplina.gerarNotificacoes(LocalDate.of(2026, 10, 5), LocalTime.NOON, 3);

        assertEquals(0, contar(lista, NotificacaoSugestaoTrancamento.class));
    }

    @Test
    void disciplinaTrancadaNaoGeraNotificacoes() throws Exception {
        faltarAlemDoLimite();
        disciplina.trancar(HOJE);

        assertTrue(disciplina.gerarNotificacoes(HOJE, LocalTime.NOON, 3).isEmpty());
    }
}
