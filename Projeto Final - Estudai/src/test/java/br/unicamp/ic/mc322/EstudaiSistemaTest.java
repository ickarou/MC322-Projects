package br.unicamp.ic.mc322;

import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.notificacoes.Notificacao;
import br.unicamp.ic.mc322.ordenacao.OrdenacaoPorPrioridade;
import br.unicamp.ic.mc322.persistencia.PersistenciaCSV;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes da fachada EstudaiSistema, que liga o modelo, a biblioteca e a persistência.
 * Cada teste usa uma pasta de dados temporária, sem abrir a interface gráfica.
 */
class EstudaiSistemaTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 8, 1);
    private static final LocalDate FIM = LocalDate.of(2026, 12, 15);

    @TempDir
    Path dir;

    private EstudaiSistema sistema;

    @BeforeEach
    void preparar() {
        sistema = new EstudaiSistema(new PersistenciaCSV(dir));
    }

    private EstudaiSistema reabrir() throws ArquivoCorrompidoException {
        EstudaiSistema novo = new EstudaiSistema(new PersistenciaCSV(dir));
        novo.carregarDados();
        return novo;
    }

    // ------------------------------------------------------------------ primeira execução

    @Test
    void primeiraExecucaoCriaUmSemestreEmBranco() throws Exception {
        sistema.carregarDados();

        assertEquals(1, sistema.getSemestres().size());
        assertNotNull(sistema.getSemestreAtivo());
        assertTrue(Files.exists(dir.resolve("semestres.csv")));
    }

    // ------------------------------------------------------------------ semestres

    @Test
    void primeiroSemestreCadastradoViraOAtivo() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);

        assertSame(s, sistema.getSemestreAtivo());
        assertNotNull(sistema.getBibliotecaRaiz().abrirSubpasta(s.getRotulo()));
    }

    @Test
    void naoCadastraOMesmoSemestreDuasVezes() throws Exception {
        sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        assertThrows(DadoInvalidoException.class, () -> sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null));
    }

    @Test
    void alternaOSemestreAtivo() throws Exception {
        sistema.cadastrarSemestre(2026, 3, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 7, 1), null);
        Semestre quarto = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);

        sistema.alternarSemestreAtivo(quarto);

        assertSame(quarto, sistema.getSemestreAtivo());
    }

    @Test
    void naoAlternaParaSemestreDesconhecido() throws Exception {
        Semestre deFora = new Semestre(2026, 4, INICIO, FIM, null);
        assertThrows(IllegalArgumentException.class, () -> sistema.alternarSemestreAtivo(deFora));
    }

    @Test
    void removerOUltimoSemestreCriaUmEmBranco() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);

        sistema.removerSemestre(s);

        assertEquals(1, sistema.getSemestres().size());
        assertNotSame(s, sistema.getSemestreAtivo());
    }

    // ------------------------------------------------------------------ disciplinas e atividades

    @Test
    void cadastrarDisciplinaCriaAPastaNaBiblioteca() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina d = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);

        assertNotNull(d.getPastaDisciplina());
        assertTrue(Files.isDirectory(d.getPastaDisciplina().getCaminhoAtual()));
    }

    @Test
    void removerDisciplinaApagaAPasta() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina d = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        Path pasta = d.getPastaDisciplina().getCaminhoAtual();

        sistema.removerDisciplina(s, d);

        assertNull(s.buscarDisciplina("MC322"));
        assertFalse(Files.exists(pasta));
    }

    @Test
    void listaEFiltraAsAtividadesDoSemestreAtivo() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        Disciplina calc = sistema.cadastrarDisciplina(s, "MA111", "Cálculo", "Ana", 6);
        Leitura leitura = new Leitura("Ler capítulo", LocalDate.of(2026, 10, 1), Prioridade.BAIXA, poo, 10, 0);
        Prova prova = new Prova("Prova de limites", LocalDate.of(2026, 10, 20), Prioridade.ALTA, calc, "P1", 50, "");
        poo.adicionarAtividade(leitura);
        calc.adicionarAtividade(prova);

        // Ordem padrão: por prazo.
        assertEquals(List.of(leitura, prova), sistema.listarAtividadesSemestreAtivo(false));

        // Trocando a estratégia: por prioridade.
        sistema.setOrdenadorAtividades(new OrdenacaoPorPrioridade());
        assertEquals(List.of(prova, leitura), sistema.listarAtividadesSemestreAtivo(false));

        assertEquals(List.of(prova), sistema.filtrarAtividades(null, Prova.class, null, null, false));
        assertEquals(List.of(leitura), sistema.filtrarAtividades(poo, null, null, null, false));
        assertEquals(List.of(prova), sistema.filtrarAtividades(null, null, null, "LIMITES", false));
    }

    @Test
    void atividadesDeDisciplinaTrancadaSoAparecemSePedir() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, LocalDate.of(2026, 9, 30));
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        poo.adicionarAtividade(new Leitura("Cap. 1", LocalDate.of(2026, 10, 1), Prioridade.MEDIA, poo, 10, 0));
        poo.trancar(LocalDate.of(2026, 9, 1), s.getDataLimiteTrancamento());

        List<Atividade> semTrancadas = sistema.listarAtividadesSemestreAtivo(false);
        List<Atividade> comTrancadas = sistema.listarAtividadesSemestreAtivo(true);

        assertTrue(semTrancadas.isEmpty());
        assertEquals(1, comTrancadas.size());
    }

    @Test
    void ordenadorNuloEhRecusado() {
        assertThrows(IllegalArgumentException.class, () -> sistema.setOrdenadorAtividades(null));
    }

    // ------------------------------------------------------------------ salvar e carregar

    @Test
    void dadosSalvosVoltamAoReabrir() throws Exception {
        sistema.cadastrarSemestre(2026, 3, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 7, 1), null);
        Semestre quarto = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        sistema.cadastrarDisciplina(quarto, "MC322", "POO", "Marcelo", 4);
        sistema.alternarSemestreAtivo(quarto);
        sistema.salvarDados();

        EstudaiSistema reaberto = reabrir();

        assertEquals(2, reaberto.getSemestres().size());
        assertEquals(quarto.getId(), reaberto.getSemestreAtivo().getId());
        assertNotNull(reaberto.getSemestreAtivo().buscarDisciplina("MC322"));
    }

    @Test
    void carregarSubstituiOEstadoEmVezDeDuplicar() throws Exception {
        sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        sistema.salvarDados();

        sistema.carregarDados();
        sistema.carregarDados();

        assertEquals(1, sistema.getSemestres().size());
    }

    @Test
    void arquivoComLinhaRuimAvisaMasCarregaOQueDa() throws Exception {
        sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        sistema.salvarDados();
        Files.writeString(dir.resolve("semestres.csv"), "linha;estragada" + System.lineSeparator(),
                StandardCharsets.UTF_8, StandardOpenOption.APPEND);

        EstudaiSistema novo = new EstudaiSistema(new PersistenciaCSV(dir));
        ArquivoCorrompidoException e = assertThrows(ArquivoCorrompidoException.class, novo::carregarDados);

        assertTrue(e.getMessage().contains("semestres.csv"));
        assertEquals(1, novo.getSemestres().size());
    }

    // ------------------------------------------------------------------ notificações

    @Test
    void dispensarNotificacaoFicaGravado() throws Exception {
        LocalDate hoje = LocalDate.of(2026, 9, 28);
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        poo.adicionarAtividade(new Leitura("Cap. 1", hoje.plusDays(1), Prioridade.MEDIA, poo, 10, 0));
        poo.adicionarAtividade(new Leitura("Cap. 2", hoje.plusDays(2), Prioridade.MEDIA, poo, 10, 0));
        sistema.atualizarNotificacoes(hoje, LocalTime.NOON);
        assertEquals(2, sistema.contarNotificacoesNaoLidas());

        Notificacao primeira = sistema.listarNotificacoes(true).get(0);
        sistema.dispensarNotificacao(primeira);
        assertEquals(1, sistema.contarNotificacoesNaoLidas());

        EstudaiSistema reaberto = reabrir();
        reaberto.atualizarNotificacoes(hoje, LocalTime.NOON);
        assertEquals(1, reaberto.contarNotificacoesNaoLidas());
    }

    @Test
    void limparTodasMarcaTudoComoLido() throws Exception {
        LocalDate hoje = LocalDate.of(2026, 9, 28);
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        poo.adicionarAtividade(new Leitura("Cap. 1", hoje.minusDays(3), Prioridade.MEDIA, poo, 10, 0));
        sistema.atualizarNotificacoes(hoje, LocalTime.NOON);

        sistema.limparTodasNotificacoes();

        assertEquals(0, sistema.contarNotificacoesNaoLidas());
    }
}
