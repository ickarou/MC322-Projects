package br.unicamp.ic.mc322.notificacoes;

import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.HorarioAula;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testes das notificações: urgência, mensagem, chave única e ordenação. */
class NotificacaoTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 10, 15);

    @Test
    void prazoProximoTemSempreAMesmaUrgencia() {
        // A urgência é a do tipo (F44); o que muda com os dias restantes é a faixa, que vai na chave.
        assertEquals(2, new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 0).getNivelUrgencia());
        assertEquals(2, new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 2).getNivelUrgencia());
        assertEquals(2, new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 5).getNivelUrgencia());
    }

    @Test
    void avisosComAMesmaChaveSaoIguais() {
        // Gerados em momentos diferentes, mas sobre a mesma atividade, prazo e faixa: é o mesmo aviso.
        NotificacaoAtraso a = new NotificacaoAtraso("a", "Prova", "POO", PRAZO);
        NotificacaoAtraso b = new NotificacaoAtraso("a", "Prova", "POO", PRAZO);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new NotificacaoAtraso("b", "Lista", "POO", PRAZO));
    }

    @Test
    void mensagemDoPrazoProximo() {
        assertTrue(new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 0).gerarMensagem().contains("hoje"));
        assertTrue(new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 1).gerarMensagem().contains("amanhã"));
        assertTrue(new NotificacaoPrazoProximo("a", "Prova", "POO", PRAZO, 4).gerarMensagem().contains("em 4 dias"));
    }

    @Test
    void atrasoSoPerdeParaSugestaoDeTrancamento() {
        NotificacaoAtraso n = new NotificacaoAtraso("a", "Lista 1", "POO", PRAZO);
        assertEquals(4, n.getNivelUrgencia());
        assertEquals("Atraso", n.getTipoNotificacao());
        assertTrue(n.gerarMensagem().contains("15/10"));
    }

    @Test
    void riscoDeFaltasMostraOQueRestaOuOQuePassou() {
        NotificacaoRiscoFaltas atencao = new NotificacaoRiscoFaltas("MC322", "POO", 12, 15, PRAZO);
        NotificacaoRiscoFaltas reprovado = new NotificacaoRiscoFaltas("MC322", "POO", 16, 15, PRAZO);

        assertEquals(3, atencao.getNivelUrgencia());
        assertTrue(atencao.gerarMensagem().contains("Restam 3"));
        assertEquals(3, reprovado.getNivelUrgencia());
        assertTrue(reprovado.gerarMensagem().contains("acima do limite"));
    }

    @Test
    void proximaAulaMostraHorarioESala() throws Exception {
        HorarioAula aula = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01");
        NotificacaoProximaAula n = new NotificacaoProximaAula("MC322", "POO", aula, PRAZO);

        assertEquals("Aula de POO hoje às 10:00, sala CB01.", n.gerarMensagem());
        assertEquals(1, n.getNivelUrgencia());
    }

    @Test
    void sugestaoDeTrancamentoTemAMensagemNeutraDaF43() {
        NotificacaoSugestaoTrancamento n = new NotificacaoSugestaoTrancamento("MC322", "POO", LocalDate.of(2026, 9, 30));
        assertEquals("Sua situação em POO indica reprovação. O prazo para trancamento termina em 30/09.",
                n.gerarMensagem());
        assertEquals(5, n.getNivelUrgencia());
    }

    @Test
    void ordemDeUrgenciaDaAtividade2() throws Exception {
        // F44: sugestão de trancamento > atraso > risco por faltas > prazo próximo > próxima aula.
        HorarioAula aula = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), "");
        Notificacao proximaAula = new NotificacaoProximaAula("MC322", "POO", aula, PRAZO);
        Notificacao venceHoje = new NotificacaoPrazoProximo("a", "T", "POO", PRAZO, 0);
        Notificacao faltas = new NotificacaoRiscoFaltas("MC322", "POO", 16, 15, PRAZO.minusDays(30));
        Notificacao atraso = new NotificacaoAtraso("b", "L", "POO", PRAZO.minusDays(2));
        Notificacao trancamento = new NotificacaoSugestaoTrancamento("MC322", "POO", PRAZO.plusDays(5));
        List<Notificacao> lista = new ArrayList<>(List.of(proximaAula, venceHoje, faltas, atraso, trancamento));

        Collections.sort(lista);

        assertEquals(List.of(trancamento, atraso, faltas, venceHoje, proximaAula), lista);
    }

    @Test
    void entreAvisosDePrazoOMaisProximoVemPrimeiro() {
        Notificacao emTresDias = new NotificacaoPrazoProximo("a", "T", "POO", PRAZO.plusDays(3), 3);
        Notificacao hoje = new NotificacaoPrazoProximo("b", "T", "POO", PRAZO, 0);
        List<Notificacao> lista = new ArrayList<>(List.of(emTresDias, hoje));

        Collections.sort(lista);

        assertEquals(List.of(hoje, emTresDias), lista);
    }

    @Test
    void chaveUnicaIdentificaTipoItemEData() {
        NotificacaoAtraso a = new NotificacaoAtraso("id-1", "Lista", "POO", PRAZO);
        NotificacaoAtraso b = new NotificacaoAtraso("id-1", "Outro título", "POO", PRAZO);
        NotificacaoAtraso c = new NotificacaoAtraso("id-2", "Lista", "POO", PRAZO);

        assertEquals("NotificacaoAtraso:id-1:2026-10-15", a.getChaveUnica());
        assertEquals(a.getChaveUnica(), b.getChaveUnica());
        assertNotEquals(a.getChaveUnica(), c.getChaveUnica());
        assertEquals(a.getChaveUnica(), a.toCSV());
    }

    @Test
    void avisoDePrazoTemChaveDiferenteParaCadaUrgencia() {
        // Dispensar o "vence em 3 dias" não esconde o "vence amanhã".
        Notificacao emTresDias = new NotificacaoPrazoProximo("id-1", "Prova", "POO", PRAZO, 3);
        Notificacao amanha = new NotificacaoPrazoProximo("id-1", "Prova", "POO", PRAZO, 1);
        assertNotEquals(emTresDias.getChaveUnica(), amanha.getChaveUnica());
    }

    @Test
    void guardaADataDeReferencia() {
        assertEquals(PRAZO, new NotificacaoAtraso("a", "Lista", "POO", PRAZO).getDataReferencia());
    }

    @Test
    void ordenaPorUrgenciaEDepoisPorData() {
        Notificacao poucoUrgente = new NotificacaoPrazoProximo("a", "T", "POO", PRAZO, 5);
        Notificacao urgenteDepois = new NotificacaoAtraso("b", "T", "POO", PRAZO.plusDays(1));
        Notificacao urgenteAntes = new NotificacaoAtraso("c", "T", "POO", PRAZO);
        List<Notificacao> lista = new ArrayList<>(List.of(poucoUrgente, urgenteDepois, urgenteAntes));

        Collections.sort(lista);

        assertEquals(List.of(urgenteAntes, urgenteDepois, poucoUrgente), lista);
    }
}
