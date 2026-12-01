package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.exceptions.NotaInvalidaException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.StatusAtividade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da Prova e do que ela herda de AtividadeAvaliativa (sigla, peso, nota, checklist). */
class ProvaTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 12, 1);

    private Disciplina disciplina;
    private Prova p1;

    @BeforeEach
    void preparar() throws Exception {
        disciplina = new Disciplina("MC322", "POO", "Marcelo", 4);
        p1 = new Prova("Prova 1", PRAZO, Prioridade.ALTA, disciplina, "p1", 40, "Herança e polimorfismo");
        disciplina.adicionarAtividade(p1);
    }

    private Prova novaProva(String sigla, double peso) throws Exception {
        Prova p = new Prova("Prova " + sigla, PRAZO, Prioridade.MEDIA, disciplina, sigla, peso, "");
        disciplina.adicionarAtividade(p);
        return p;
    }

    // ------------------------------------------------------------------ criação

    @Test
    void criaProvaComSiglaEmMaiusculas() {
        assertEquals("P1", p1.getSigla());
        assertEquals(40, p1.getPeso(), 0.001);
        assertEquals("Herança e polimorfismo", p1.getConteudo());
        assertEquals(TipoAtividade.PROVA, p1.getTipoAtividade());
        assertFalse(p1.isSubstitutiva());
    }

    @Test
    void recusaSiglaQueNaoComecaComLetra() {
        assertThrows(DadoInvalidoException.class,
                () -> new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "1P", 10, ""));
    }

    @Test
    void siglaSoAceitaLetrasNumerosESublinhado() throws Exception {
        assertThrows(DadoInvalidoException.class,
                () -> new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "P-1", 10, ""));
        assertThrows(DadoInvalidoException.class,
                () -> new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "Éxame", 10, ""));
        assertEquals("LISTA_3", new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "Lista_3", 10, "").getSigla());
    }

    @Test
    void recusaPesoForaDoIntervalo() {
        assertThrows(NotaInvalidaException.class,
                () -> new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "P9", 101, ""));
        assertThrows(NotaInvalidaException.class,
                () -> new Prova("Prova", PRAZO, Prioridade.MEDIA, disciplina, "P9", -1, ""));
    }

    // ------------------------------------------------------------------ nota

    @Test
    void lancarNotaEncerraAProva() throws Exception {
        assertFalse(p1.possuiNotaLancada());

        p1.lancarNota(8.5);

        assertEquals(8.5, p1.getNota(), 0.001);
        assertTrue(p1.estaEncerrada());
        assertEquals(StatusAtividade.CONCLUIDA, p1.getStatus(PRAZO.plusDays(5)));
    }

    @Test
    void removerNotaVoltaAoStatusPeloPrazo() throws Exception {
        p1.lancarNota(8.5);
        p1.removerNota();

        assertNull(p1.getNota());
        assertEquals(StatusAtividade.ATRASADA, p1.getStatus(PRAZO.plusDays(5)));
    }

    @Test
    void recusaNotaForaDoIntervalo() {
        assertThrows(NotaInvalidaException.class, () -> p1.lancarNota(10.1));
        assertThrows(NotaInvalidaException.class, () -> p1.lancarNota(-0.5));
        assertNull(p1.getNota());
    }

    // ------------------------------------------------------------------ peso

    @Test
    void trocarPesoRespeitaASomaDaDisciplina() throws Exception {
        novaProva("P2", 50);   // 40 + 50 = 90

        p1.setPeso(50);        // 50 + 50 = 100: pode
        assertEquals(50, p1.getPeso(), 0.001);

        assertThrows(NotaInvalidaException.class, () -> p1.setPeso(60));   // 60 + 50 = 110
        assertEquals(50, p1.getPeso(), 0.001);
    }

    // ------------------------------------------------------------------ checklist

    @Test
    void progressoEhAFracaoDoChecklistMarcada() throws Exception {
        p1.adicionarItem("Herança");
        p1.adicionarItem("Interfaces");
        p1.adicionarItem("Exceções");
        p1.adicionarItem("Strategy");
        assertEquals(0.0, p1.calcularProgresso(), 0.001);

        p1.alternarItem(0, true);
        assertEquals(0.25, p1.calcularProgresso(), 0.001);

        p1.alternarItem(0, false);
        assertEquals(0.0, p1.calcularProgresso(), 0.001);
    }

    @Test
    void editaERemoveItensDoChecklist() throws Exception {
        p1.adicionarItem("Heranca");
        p1.editarItem(0, "Herança");
        assertEquals("Herança", p1.getChecklist().get(0).getDescricao());

        p1.removerItem(0);
        assertTrue(p1.getChecklist().isEmpty());
    }

    @Test
    void indiceInexistenteNoChecklistLancaExcecao() {
        assertThrows(DadoInvalidoException.class, () -> p1.alternarItem(0, true));
        assertThrows(DadoInvalidoException.class, () -> p1.removerItem(-1));
    }

    @Test
    void conferirPesoNaoTrocaOPeso() throws Exception {
        novaProva("p2", 50);
        p1.conferirPeso(50);   // 50 + 50 = 100: pode
        assertEquals(40, p1.getPeso(), 0.001);
        assertThrows(NotaInvalidaException.class, () -> p1.conferirPeso(51));   // passaria de 100
        assertEquals(40, p1.getPeso(), 0.001);
    }

    // ------------------------------------------------------------------ substitutiva

    @Test
    void tornarSubstitutivaZeraOPeso() throws Exception {
        Prova sub = novaProva("SUB", 10);
        sub.tornarSubstitutiva(p1);

        assertTrue(sub.isSubstitutiva());
        assertSame(p1, sub.getProvaSubstituida());
        assertEquals(0, sub.getPeso(), 0.001);
    }

    @Test
    void substitutivaNaoAceitaPesoProprio() throws Exception {
        Prova sub = novaProva("SUB", 0);
        sub.tornarSubstitutiva(p1);

        assertThrows(NotaInvalidaException.class, () -> sub.setPeso(10));
    }

    @Test
    void provaNaoSubstituiASiMesma() {
        assertThrows(IllegalArgumentException.class, () -> p1.tornarSubstitutiva(p1));
    }

    @Test
    void provaNaoPodeTerDuasSubstitutivas() throws Exception {
        novaProva("SUB", 0).tornarSubstitutiva(p1);
        Prova outra = novaProva("SUB2", 0);

        assertThrows(IllegalArgumentException.class, () -> outra.tornarSubstitutiva(p1));
    }

    @Test
    void substitutivaNaoPodeSerSubstituida() throws Exception {
        Prova sub = novaProva("SUB", 0);
        sub.tornarSubstitutiva(p1);
        Prova outra = novaProva("SUB2", 0);

        assertThrows(IllegalArgumentException.class, () -> outra.tornarSubstitutiva(sub));
    }

    @Test
    void substitutivaPrecisaSerDaMesmaDisciplina() throws Exception {
        Disciplina outraDisciplina = new Disciplina("MA111", "Cálculo", "Ana", 6);
        Prova deOutra = new Prova("P1", PRAZO, Prioridade.MEDIA, outraDisciplina, "P1", 50, "");

        assertThrows(IllegalArgumentException.class, () -> deOutra.tornarSubstitutiva(p1));
    }

    @Test
    void removerProvaSubstituidaDesfazASubstitutiva() throws Exception {
        Prova sub = novaProva("SUB", 0);
        sub.tornarSubstitutiva(p1);

        disciplina.removerAtividade(p1.getId());

        assertFalse(sub.isSubstitutiva());
    }
}
