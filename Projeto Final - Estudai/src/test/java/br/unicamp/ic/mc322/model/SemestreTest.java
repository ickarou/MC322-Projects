package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.exceptions.ConflitoDeHorarioException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.exceptions.PrazoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testes do Semestre: datas, disciplinas, grade semanal e progresso. */
class SemestreTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 8, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 12, 15);
    private static final LocalDate LIMITE = LocalDate.of(2026, 9, 30);

    private Semestre semestre;

    @BeforeEach
    void preparar() throws Exception {
        semestre = new Semestre(2026, 4, INICIO, FIM, LIMITE);
    }

    @Test
    void criaSemestreComOsDadosInformados() {
        assertEquals(2026, semestre.getAno());
        assertEquals(4, semestre.getNumeroSemestre());
        assertEquals(LIMITE, semestre.getDataLimiteTrancamento());
        assertTrue(semestre.getDisciplinas().isEmpty());
    }

    @Test
    void recusaSemestreQueTerminaAntesDeComecar() {
        assertThrows(PrazoInvalidoException.class, () -> new Semestre(2026, 1, FIM, INICIO, null));
    }

    @Test
    void recusaLimiteDeTrancamentoForaDoSemestre() {
        assertThrows(PrazoInvalidoException.class,
                () -> new Semestre(2026, 1, INICIO, FIM, LocalDate.of(2027, 1, 10)));
    }

    @Test
    void recusaAnoInvalido() {
        assertThrows(PrazoInvalidoException.class, () -> new Semestre(1999, 1, INICIO, FIM, null));
    }

    @Test
    void contemSoAsDatasDentroDoIntervalo() {
        assertTrue(semestre.contem(INICIO));
        assertTrue(semestre.contem(LocalDate.of(2026, 10, 10)));
        assertFalse(semestre.contem(LocalDate.of(2026, 7, 31)));
        assertFalse(semestre.contem(null));
    }

    @Test
    void cadastraEBuscaDisciplina() throws Exception {
        Disciplina d = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);

        assertSame(d, semestre.buscarDisciplina("mc322"));
        assertSame(semestre, d.getSemestre());
        assertEquals(1, semestre.getDisciplinas().size());
    }

    @Test
    void naoAceitaDuasDisciplinasComOMesmoCodigo() throws Exception {
        semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        assertThrows(DadoInvalidoException.class, () -> semestre.cadastrarDisciplina("MC322", "Outra", "X", 2));
    }

    @Test
    void removerDisciplinaDesfazORelacionamento() throws Exception {
        Disciplina d = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        semestre.removerDisciplina(d);

        assertNull(semestre.buscarDisciplina("MC322"));
        assertNull(d.getSemestre());
    }

    @Test
    void horarioDeUmaDisciplinaNaoPodeColidirComOutraDoSemestre() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        Disciplina calc = semestre.cadastrarDisciplina("MA111", "Cálculo", "Ana", 6);
        poo.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), ""));

        HorarioAula colide = new HorarioAula(DiaSemana.TERCA, LocalTime.of(11, 0), LocalTime.of(13, 0), "");
        assertThrows(ConflitoDeHorarioException.class, () -> calc.adicionarHorario(colide));
    }

    @Test
    void gradeSemanalFicaOrdenadaPorDiaEHora() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        Disciplina calc = semestre.cadastrarDisciplina("MA111", "Cálculo", "Ana", 6);
        HorarioAula quarta = new HorarioAula(DiaSemana.QUARTA, LocalTime.of(8, 0), LocalTime.of(10, 0), "");
        HorarioAula segundaTarde = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(14, 0), LocalTime.of(16, 0), "");
        HorarioAula segundaManha = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(8, 0), LocalTime.of(10, 0), "");
        poo.adicionarHorario(quarta);
        calc.adicionarHorario(segundaTarde);
        poo.adicionarHorario(segundaManha);

        assertEquals(List.of(segundaManha, segundaTarde, quarta), semestre.obterGradeSemanal());
        assertEquals(List.of(segundaManha, segundaTarde), semestre.obterAulasDoDia(DiaSemana.SEGUNDA));
    }

    @Test
    void disciplinaTrancadaSaiDaGrade() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        poo.adicionarHorario(new HorarioAula(DiaSemana.SEXTA, LocalTime.of(8, 0), LocalTime.of(10, 0), ""));
        poo.trancar(LocalDate.of(2026, 9, 1));

        assertTrue(semestre.obterGradeSemanal().isEmpty());
    }

    @Test
    void encontraAProximaAula() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        HorarioAula segunda = new HorarioAula(DiaSemana.SEGUNDA, LocalTime.of(10, 0), LocalTime.of(12, 0), "");
        HorarioAula quinta = new HorarioAula(DiaSemana.QUINTA, LocalTime.of(10, 0), LocalTime.of(12, 0), "");
        poo.adicionarHorario(segunda);
        poo.adicionarHorario(quinta);

        assertSame(segunda, semestre.obterProximaAula(DiaSemana.SEGUNDA, LocalTime.of(9, 0)));
        assertSame(quinta, semestre.obterProximaAula(DiaSemana.SEGUNDA, LocalTime.of(11, 0)));
        // Depois da última aula da semana, volta para a segunda.
        assertSame(segunda, semestre.obterProximaAula(DiaSemana.SEXTA, LocalTime.of(8, 0)));
    }

    @Test
    void semAulasNaoHaProximaAula() {
        assertNull(semestre.obterProximaAula(DiaSemana.SEGUNDA, LocalTime.NOON));
    }

    @Test
    void progressoEhAFracaoDeAtividadesConcluidas() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        LocalDate prazo = LocalDate.of(2026, 11, 1);
        Leitura lida = new Leitura("Cap. 1", prazo, Prioridade.MEDIA, poo, 10, 10);
        Leitura naoLida = new Leitura("Cap. 2", prazo, Prioridade.MEDIA, poo, 10, 0);
        poo.adicionarAtividade(lida);
        poo.adicionarAtividade(naoLida);

        assertEquals(0.5, semestre.calcularProgresso(), 0.001);
    }

    @Test
    void prazoDaAtividadePrecisaEstarDentroDoSemestre() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        assertThrows(PrazoInvalidoException.class,
                () -> new Leitura("Cap. 1", LocalDate.of(2027, 2, 1), Prioridade.MEDIA, poo, 10, 0));
    }

    @Test
    void editarDatasNaoPodeDeixarAtividadeDeFora() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        poo.adicionarAtividade(new Leitura("Cap. 1", LocalDate.of(2026, 12, 10), Prioridade.MEDIA, poo, 10, 0));

        // O novo fim (30/11) deixaria o prazo de 10/12 fora do semestre.
        assertThrows(PrazoInvalidoException.class,
                () -> semestre.editar(2026, 4, INICIO, LocalDate.of(2026, 11, 30), LIMITE));
        assertEquals(FIM, semestre.getDataFim());
    }

    @Test
    void disciplinaNaoPodeEstarEmDoisSemestres() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        Semestre outro = new Semestre(2027, 5, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 7, 1), null);

        assertThrows(DadoInvalidoException.class, () -> outro.adicionarDisciplina(poo));
    }

    @Test
    void faltaPrecisaEstarDentroDoSemestre() throws Exception {
        Disciplina poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        poo.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        // 05/01/2027 é terça (dia de aula), mas fica depois do fim do semestre
        assertThrows(DadoInvalidoException.class, () -> poo.registrarFalta(LocalDate.of(2027, 1, 5), 2));
        assertTrue(poo.getFaltas().isEmpty());
    }
}
