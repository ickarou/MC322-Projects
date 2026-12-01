package br.unicamp.ic.mc322;

import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.model.SituacaoDisciplina;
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

    /**
     * Abre o sistema como na primeira execução (cria um semestre em branco), cadastra o semestre
     * 2026/4, deixa ele ativo e tira o semestre em branco. Necessário antes de salvar.
     */
    private Semestre carregarComSemestre() throws Exception {
        sistema.carregarDados();
        Semestre emBranco = sistema.getSemestreAtivo();
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, LocalDate.of(2026, 9, 30));
        sistema.alternarSemestreAtivo(s);
        sistema.removerSemestre(emBranco);
        return s;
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

        assertTrue(sistema.isDadosCarregados());
        assertEquals(1, sistema.getSemestres().size());
        assertNotNull(sistema.getSemestreAtivo());
        assertTrue(Files.exists(dir.resolve("semestres.csv")));
    }

    @Test
    void naoSalvaSemTerCarregadoAntes() throws Exception {
        sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);

        assertThrows(ArquivoCorrompidoException.class, sistema::salvarDados);
        assertFalse(Files.exists(dir.resolve("semestres.csv")), "nada foi gravado");
    }

    @Test
    void arquivoIlegivelNaoApagaOsDadosAoSalvar() throws Exception {
        // semestres.csv é uma pasta: a leitura falha por completo.
        Files.createDirectories(dir.resolve("semestres.csv"));

        assertThrows(ArquivoCorrompidoException.class, sistema::carregarDados);
        assertFalse(sistema.isDadosCarregados());
        assertThrows(ArquivoCorrompidoException.class, sistema::salvarDados);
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

    @Test
    void editarSemestreRenomeiaAPastaDaBiblioteca() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        String rotuloAntigo = s.getRotulo();

        sistema.editarSemestre(s, 2026, 5, INICIO, FIM, null);

        assertNull(sistema.getBibliotecaRaiz().abrirSubpasta(rotuloAntigo));
        assertNotNull(sistema.getBibliotecaRaiz().abrirSubpasta(s.getRotulo()));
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
    void editarCodigoDaDisciplinaRenomeiaAPasta() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina d = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        Path pastaAntiga = d.getPastaDisciplina().getCaminhoAtual();

        sistema.editarDisciplina(d, "MC323", "POO", "Marcelo", 4);

        assertEquals("MC323", d.getPastaDisciplina().getNome());
        assertTrue(Files.isDirectory(d.getPastaDisciplina().getCaminhoAtual()));
        assertFalse(Files.exists(pastaAntiga));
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
    void situacaoUsaAsMediasConfiguradas() throws Exception {
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina d = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        Prova p1 = new Prova("Prova 1", LocalDate.of(2026, 10, 1), Prioridade.MEDIA, d, "P1", 100, "");
        d.adicionarAtividade(p1);
        p1.lancarNota(6);
        assertEquals(SituacaoDisciplina.APROVADO, sistema.obterSituacao(d));   // padrão: aprova com 5

        sistema.getConfiguracao().setMediasMinimas(7.0, 3.0);

        assertEquals(SituacaoDisciplina.EM_EXAME, sistema.obterSituacao(d));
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
        poo.trancar(LocalDate.of(2026, 9, 1));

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
        Semestre quarto = carregarComSemestre();
        sistema.cadastrarSemestre(2026, 3, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 7, 1), null);
        sistema.cadastrarDisciplina(quarto, "MC322", "POO", "Marcelo", 4);
        sistema.getConfiguracao().setDiasAntecedenciaAviso(7);
        sistema.salvarDados();

        EstudaiSistema reaberto = reabrir();

        assertEquals(2, reaberto.getSemestres().size());
        assertEquals(quarto.getId(), reaberto.getSemestreAtivo().getId());
        assertNotNull(reaberto.getSemestreAtivo().buscarDisciplina("MC322"));
        assertEquals(7, reaberto.getConfiguracao().getDiasAntecedenciaAviso());
    }

    @Test
    void carregarSubstituiOEstadoEmVezDeDuplicar() throws Exception {
        carregarComSemestre();
        sistema.salvarDados();

        sistema.carregarDados();
        sistema.carregarDados();

        assertEquals(1, sistema.getSemestres().size());
    }

    @Test
    void arquivoComLinhaRuimAvisaMasCarregaOQueDa() throws Exception {
        carregarComSemestre();
        sistema.salvarDados();
        Files.writeString(dir.resolve("semestres.csv"), "linha;estragada" + System.lineSeparator(),
                StandardCharsets.UTF_8, StandardOpenOption.APPEND);

        EstudaiSistema novo = new EstudaiSistema(new PersistenciaCSV(dir));
        ArquivoCorrompidoException e = assertThrows(ArquivoCorrompidoException.class, novo::carregarDados);

        assertTrue(e.getMessage().contains("semestres.csv"));
        assertEquals(1, novo.getSemestres().size());
        assertTrue(novo.isDadosCarregados(), "o que estava certo foi carregado e pode ser salvo");
    }

    // ------------------------------------------------------------------ notificações

    @Test
    void dispensarNotificacaoFicaGravado() throws Exception {
        LocalDate hoje = LocalDate.of(2026, 9, 28);
        Semestre s = carregarComSemestre();
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        poo.adicionarAtividade(new Leitura("Cap. 1", hoje.plusDays(1), Prioridade.MEDIA, poo, 10, 0));
        poo.adicionarAtividade(new Leitura("Cap. 2", hoje.plusDays(2), Prioridade.MEDIA, poo, 10, 0));
        List<Notificacao> antes = sistema.listarNotificacoes(true, hoje, LocalTime.NOON);
        assertEquals(2, antes.size());

        sistema.dispensarNotificacao(antes.get(0));
        assertEquals(1, sistema.listarNotificacoes(true, hoje, LocalTime.NOON).size());

        EstudaiSistema reaberto = reabrir();
        assertEquals(1, reaberto.listarNotificacoes(true, hoje, LocalTime.NOON).size());
    }

    @Test
    void notificacoesRefletemAsMudancasNaHora() throws Exception {
        LocalDate hoje = LocalDate.of(2026, 9, 28);
        Semestre s = sistema.cadastrarSemestre(2026, 4, INICIO, FIM, null);
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        Leitura leitura = new Leitura("Cap. 1", hoje.plusDays(1), Prioridade.MEDIA, poo, 10, 0);
        poo.adicionarAtividade(leitura);
        assertEquals(1, sistema.listarNotificacoes(true, hoje, LocalTime.NOON).size());

        leitura.concluir();

        assertTrue(sistema.listarNotificacoes(true, hoje, LocalTime.NOON).isEmpty());
    }

    @Test
    void limparTodasDispensaTudo() throws Exception {
        Semestre s = carregarComSemestre();
        Disciplina poo = sistema.cadastrarDisciplina(s, "MC322", "POO", "Marcelo", 4);
        // 12 faltas de 15 possíveis geram aviso de risco em qualquer data. 01/09/2026 é terça, dia de aula.
        poo.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        poo.registrarFalta(LocalDate.of(2026, 9, 1), 12);
        assertFalse(sistema.listarNotificacoes(true).isEmpty());

        sistema.limparTodasNotificacoes();

        assertEquals(0, sistema.contarNotificacoesNaoLidas());
    }
}
