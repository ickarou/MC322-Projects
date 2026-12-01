package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.atividades.Trabalho;
import br.unicamp.ic.mc322.exceptions.AtividadeNaoEncontradaException;
import br.unicamp.ic.mc322.exceptions.ConflitoDeHorarioException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.exceptions.NotaInvalidaException;
import br.unicamp.ic.mc322.exceptions.PrazoInvalidoException;
import br.unicamp.ic.mc322.medias.MediaAritmetica;
import br.unicamp.ic.mc322.medias.MediaPersonalizada;
import br.unicamp.ic.mc322.medias.MediaPonderada;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da Disciplina: cadastro, atividades, faltas, médias e situação. */
class DisciplinaTest {

    private Disciplina disciplina;
    /** Prazo no futuro, para passar pela regra "atividade nova não pode ter prazo no passado". */
    private LocalDate prazo;

    @BeforeEach
    void preparar() throws Exception {
        disciplina = new Disciplina("mc322", "Programação Orientada a Objetos", "Marcelo", 4);
        prazo = LocalDate.now().plusDays(10);
    }

    // ------------------------------------------------------------------ criação

    @Test
    void criaDisciplinaComCodigoEmMaiusculas() {
        assertEquals("MC322", disciplina.getCodigo());
        assertEquals("Programação Orientada a Objetos", disciplina.getNome());
        assertEquals(4, disciplina.getCreditos());
        assertFalse(disciplina.isTrancada());
    }

    @Test
    void recusaDisciplinaSemNome() {
        assertThrows(DadoInvalidoException.class, () -> new Disciplina("MC102", "  ", "Prof", 4));
    }

    @Test
    void recusaCreditosForaDoIntervalo() {
        assertThrows(DadoInvalidoException.class, () -> new Disciplina("MC102", "Algoritmos", "Prof", 0));
        assertThrows(DadoInvalidoException.class, () -> new Disciplina("MC102", "Algoritmos", "Prof", 31));
    }

    // ------------------------------------------------------------------ trancamento

    /** O limite de trancamento vem do semestre da disciplina. */
    private Disciplina disciplinaNoSemestre(String codigo) throws Exception {
        Semestre semestre = new Semestre(2026, 4, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 9, 30));
        return semestre.cadastrarDisciplina(codigo, "Disciplina " + codigo, "Prof", 4);
    }

    @Test
    void trancaDentroDoPrazo() throws Exception {
        Disciplina d = disciplinaNoSemestre("MC322");
        d.trancar(LocalDate.of(2026, 9, 1));
        assertTrue(d.isTrancada());
        assertEquals(SituacaoDisciplina.TRANCADA, d.obterSituacaoAtual());
    }

    @Test
    void naoTrancaDepoisDoPrazo() throws Exception {
        Disciplina d = disciplinaNoSemestre("MC322");
        PrazoInvalidoException e = assertThrows(PrazoInvalidoException.class, () -> d.trancar(LocalDate.of(2026, 10, 1)));
        assertTrue(e.getMessage().contains("30/09/2026"));   // data no formato brasileiro
        assertFalse(d.isTrancada());
    }

    @Test
    void naoDestrancaSeOutraDisciplinaOcupouOHorario() throws Exception {
        Disciplina poo = disciplinaNoSemestre("MC322");
        Semestre semestre = poo.getSemestre();
        poo.adicionarHorario(new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), ""));
        poo.trancar(LocalDate.of(2026, 9, 1));

        // Trancada, o horário dela fica livre e outra disciplina pode usá-lo.
        Disciplina calc = semestre.cadastrarDisciplina("MA111", "Cálculo", "Ana", 6);
        calc.adicionarHorario(new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), ""));

        assertThrows(ConflitoDeHorarioException.class, poo::destrancar);
        assertTrue(poo.isTrancada());
    }

    // ------------------------------------------------------------------ horários

    @Test
    void recusaHorariosQueSeSobrepoem() throws Exception {
        disciplina.adicionarHorario(new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        HorarioAula conflitante = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(11, 0), LocalTime.of(13, 0), "CB02");

        assertThrows(ConflitoDeHorarioException.class, () -> disciplina.adicionarHorario(conflitante));
        assertEquals(1, disciplina.getHorarios().size());
    }

    // ------------------------------------------------------------------ atividades

    @Test
    void cadastraAtividadesNaDisciplina() throws Exception {
        Prova p = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.ALTA, "P1", 50, "Herança");
        Trabalho t = disciplina.cadastrarTrabalho("Projeto", prazo, Prioridade.MEDIA, "T1", 50, true, "GitHub");
        Leitura l = disciplina.cadastrarLeitura("Cap. 1", prazo, Prioridade.BAIXA, 30, 0);

        assertEquals(3, disciplina.getAtividades().size());
        assertSame(p, disciplina.buscarAvaliacao("p1"));
        assertSame(t, disciplina.buscarAvaliacao("T1"));
        assertSame(l, disciplina.buscarAtividade(l.getId()));
    }

    @Test
    void naoCadastraAtividadeComPrazoNoPassado() {
        LocalDate ontem = LocalDate.now().minusDays(1);
        assertThrows(PrazoInvalidoException.class,
                () -> disciplina.cadastrarProva("Prova", ontem, Prioridade.MEDIA, "P1", 50, ""));
        assertTrue(disciplina.getAtividades().isEmpty());
    }

    @Test
    void naoAceitaSiglaRepetida() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 30, "");
        assertThrows(DadoInvalidoException.class,
                () -> disciplina.cadastrarTrabalho("Outro", prazo, Prioridade.MEDIA, "P1", 30, false, ""));
    }

    @Test
    void somaDosPesosNaoPassaDeCem() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 70, "");
        assertThrows(NotaInvalidaException.class,
                () -> disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 40, ""));
        assertEquals(70, disciplina.somaPesos(null), 0.001);
    }

    @Test
    void removeAtividadeExistente() throws Exception {
        Prova p = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "");
        disciplina.removerAtividade(p.getId());
        assertTrue(disciplina.getAtividades().isEmpty());
    }

    @Test
    void removerAtividadeInexistenteLancaExcecao() {
        assertThrows(AtividadeNaoEncontradaException.class, () -> disciplina.removerAtividade("nao-existe"));
    }

    // ------------------------------------------------------------------ faltas

    @Test
    void limiteDeFaltasEhVinteECincoPorCentoDaCargaHoraria() {
        // 4 créditos x 15 horas = 60 horas; 25% = 15
        assertEquals(15, disciplina.calcularLimiteFaltas());
    }

    @Test
    void statusDeFaltasMudaConformeAsFaltasAumentam() throws Exception {
        disciplina.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        assertEquals(StatusFaltas.OK, disciplina.obterStatusFaltas());

        disciplina.registrarFalta(LocalDate.of(2026, 9, 1), 12);   // 12 >= 75% de 15
        assertEquals(StatusFaltas.ATENCAO, disciplina.obterStatusFaltas());
        assertEquals(3, disciplina.calcularFaltasRestantes());

        disciplina.registrarFalta(LocalDate.of(2026, 9, 8), 4);    // 16 > 15
        assertEquals(StatusFaltas.REPROVADO_POR_FALTA, disciplina.obterStatusFaltas());
        assertEquals(0, disciplina.calcularFaltasRestantes());
        assertEquals(SituacaoDisciplina.REPROVADO_POR_FALTA, disciplina.obterSituacaoAtual());
    }

    @Test
    void faltaSoPodeSerRegistradaEmDiaDeAula() throws Exception {
        disciplina.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        disciplina.adicionarHorario(new HorarioAula(DiaSemana.QUINTA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        assertEquals("Terça e Quinta", disciplina.descreverDiasDeAula());

        DadoInvalidoException e = assertThrows(DadoInvalidoException.class,
                () -> disciplina.registrarFalta(LocalDate.of(2026, 9, 2), 2));   // quarta-feira
        assertTrue(e.getMessage().contains("Terça e Quinta"));
        assertTrue(disciplina.getFaltas().isEmpty());

        disciplina.registrarFalta(LocalDate.of(2026, 9, 3), 2);   // quinta-feira
        assertEquals(2, disciplina.calcularTotalFaltasUsadas());
    }

    @Test
    void semHorariosNaoDaParaRegistrarFalta() {
        assertThrows(DadoInvalidoException.class, () -> disciplina.registrarFalta(LocalDate.of(2026, 9, 1), 2));
        assertFalse(disciplina.temAulaNoDia(DiaSemana.TERCA));
    }

    // ------------------------------------------------------------------ médias (Strategy)

    @Test
    void calculaMediaAritmeticaPorPadrao() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 40, "").lancarNota(8);
        disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 60, "").lancarNota(6);

        assertEquals(7.0, disciplina.calcularMediaAtual(), 0.001);
    }

    @Test
    void trocarParaMediaPonderadaUsaOsPesos() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 40, "").lancarNota(10);
        disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 60, "").lancarNota(5);

        disciplina.setRegraMedia(new MediaPonderada());

        // (10*40 + 5*60) / 100 = 7
        assertEquals(7.0, disciplina.calcularMediaAtual(), 0.001);
    }

    @Test
    void bonusNaAvaliacaoNaoPassaDeDez() throws Exception {
        Prova p1 = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "");
        p1.lancarNota(8);
        disciplina.adicionarBonus(3, p1);

        assertEquals(10.0, disciplina.calcularMediaAtual(), 0.001);
    }

    @Test
    void bonusNaNotaFinalSomaNaMedia() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "").lancarNota(6);
        disciplina.adicionarBonus(1, null);

        assertEquals(7.0, disciplina.calcularMediaAtual(), 0.001);
    }

    @Test
    void notaSubstitutivaOcupaOLugarDaProvaSubstituida() throws Exception {
        Prova p1 = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "");
        Prova p2 = disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 50, "");
        Prova sub = disciplina.cadastrarProvaSubstitutiva("Sub", prazo, Prioridade.MEDIA, "SUB", "", p1);
        disciplina.setRegraMedia(new MediaPonderada());

        p1.lancarNota(3);
        p2.lancarNota(7);
        sub.lancarNota(9);

        // A substitutiva usa o peso da P1: (9*50 + 7*50) / 100 = 8
        assertEquals(8.0, disciplina.calcularMediaAtual(), 0.001);
        assertEquals(0.0, sub.getPeso(), 0.001);
    }

    @Test
    void calculaNotaNecessariaNaAvaliacaoPendente() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "").lancarNota(4);
        disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 50, "");

        // (4 + x) / 2 >= 5  =>  x >= 6
        assertEquals(6.0, disciplina.calcularNotaNecessaria(5.0), 0.01);
        assertEquals(SituacaoDisciplina.EM_ANDAMENTO, disciplina.obterSituacaoAtual());
    }

    // ------------------------------------------------------------------ situação

    @Test
    void mediaAcimaDeCincoAprova() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "").lancarNota(7);
        assertEquals(SituacaoDisciplina.APROVADO, disciplina.obterSituacaoAtual());
    }

    @Test
    void mediaEntreDoisEMeioECincoLevaAoExame() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "").lancarNota(4);
        assertEquals(SituacaoDisciplina.EM_EXAME, disciplina.obterSituacaoAtual());

        disciplina.lancarNotaExame(7);   // (4 + 7) / 2 = 5,5: passou no exame, fica com 5,0
        assertEquals(5.0, disciplina.calcularMediaFinal(), 0.001);
        assertEquals(SituacaoDisciplina.APROVADO, disciplina.obterSituacaoAtual());
    }

    @Test
    void notaBaixaNoExameReprova() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "").lancarNota(4);
        disciplina.lancarNotaExame(3);   // (4 + 3) / 2 = 3,5
        assertEquals(3.5, disciplina.calcularMediaFinal(), 0.001);
        assertEquals(SituacaoDisciplina.REPROVADO, disciplina.obterSituacaoAtual());
    }

    @Test
    void mediaMuitoBaixaReprova() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 100, "").lancarNota(2);
        assertEquals(SituacaoDisciplina.REPROVADO, disciplina.obterSituacaoAtual());
    }

    @Test
    void detectaReprovacaoInevitavel() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 25, "").lancarNota(0);
        disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 25, "").lancarNota(0);
        disciplina.cadastrarProva("Prova 3", prazo, Prioridade.MEDIA, "P3", 25, "").lancarNota(0);
        disciplina.cadastrarProva("Prova 4", prazo, Prioridade.MEDIA, "P4", 25, "");

        // Mesmo com 10 na P4, a média seria 2,5, que não é maior que 2,5.
        assertTrue(disciplina.isReprovacaoInevitavel());
        assertEquals(SituacaoDisciplina.REPROVACAO_INEVITAVEL, disciplina.obterSituacaoAtual());
    }

    @Test
    void semAvaliacoesASituacaoEhEmAndamento() {
        assertEquals(SituacaoDisciplina.EM_ANDAMENTO, disciplina.obterSituacaoAtual());
    }

    @Test
    void formulaQueNaoPodeSerCalculadaDaSituacaoFormulaInvalida() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "").lancarNota(5);
        disciplina.cadastrarProva("Prova 2", prazo, Prioridade.MEDIA, "P2", 50, "").lancarNota(0);
        disciplina.setRegraMedia(new MediaPersonalizada("P1 / P2", null, null));   // 5 / 0

        assertEquals(SituacaoDisciplina.FORMULA_INVALIDA, disciplina.obterSituacaoAtual());
    }

    @Test
    void formulaComSiglaInexistenteEhRecusada() throws Exception {
        disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "");
        MediaPersonalizada regra = new MediaPersonalizada("(P1 + P9) / 2", null, null);

        assertThrows(FormulaInvalidaException.class, () -> disciplina.setRegraMedia(regra));
        assertInstanceOf(MediaAritmetica.class, disciplina.getRegraMedia());
    }

    @Test
    void naoRemoveAvaliacaoUsadaPelaFormula() throws Exception {
        Prova p1 = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "");
        disciplina.setRegraMedia(new MediaPersonalizada("P1", null, null));

        assertThrows(FormulaInvalidaException.class, () -> disciplina.removerAtividade(p1.getId()));
        assertEquals(1, disciplina.getAtividades().size());
    }

    @Test
    void bonusNaoPodeApontarParaASubstitutiva() throws Exception {
        Prova p1 = disciplina.cadastrarProva("Prova 1", prazo, Prioridade.MEDIA, "P1", 50, "");
        Prova sub = disciplina.cadastrarProvaSubstitutiva("Sub", prazo, Prioridade.MEDIA, "SUB", "", p1);

        assertThrows(NotaInvalidaException.class, () -> disciplina.adicionarBonus(1, sub));
        assertTrue(disciplina.getBonus().isEmpty());
    }

    @Test
    void notaDoExameForaDoIntervaloEhRecusada() {
        assertThrows(NotaInvalidaException.class, () -> disciplina.lancarNotaExame(11));
        assertNull(disciplina.getNotaExame());
    }
}
