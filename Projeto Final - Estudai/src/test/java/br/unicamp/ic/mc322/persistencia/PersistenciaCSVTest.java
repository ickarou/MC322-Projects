package br.unicamp.ic.mc322.persistencia;

import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.atividades.Trabalho;
import br.unicamp.ic.mc322.biblioteca.Livro;
import br.unicamp.ic.mc322.biblioteca.MaterialBiblioteca;
import br.unicamp.ic.mc322.biblioteca.PastaBiblioteca;
import br.unicamp.ic.mc322.biblioteca.TipoMaterial;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.medias.MediaAritmetica;
import br.unicamp.ic.mc322.medias.MediaPersonalizada;
import br.unicamp.ic.mc322.model.Configuracao;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.Semestre;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de salvar e carregar os dados em CSV.
 * Cada teste usa uma pasta temporária própria (@TempDir), isolada dos dados reais do aplicativo.
 */
class PersistenciaCSVTest {

    @TempDir
    Path dir;

    private PersistenciaCSV persistencia;
    private Semestre semestre;
    private Disciplina poo;
    private Leitura leitura;
    private Configuracao configuracao;
    private double mediaAntes;

    /** Monta um semestre com uma disciplina "completa": horário, falta, provas, trabalho, leitura, bônus e fórmula. */
    @BeforeEach
    void preparar() throws Exception {
        persistencia = new PersistenciaCSV(dir);
        configuracao = new Configuracao();
        configuracao.setDiasAntecedenciaAviso(5);

        semestre = new Semestre(2026, 4, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 9, 30));
        poo = semestre.cadastrarDisciplina("MC322", "POO", "Marcelo", 4);
        poo.adicionarHorario(new HorarioAula(DiaSemana.TERCA, LocalTime.of(10, 0), LocalTime.of(12, 0), "CB01"));
        poo.registrarFalta(LocalDate.of(2026, 9, 1), 2);

        LocalDate prazo = LocalDate.of(2026, 10, 15);
        Prova p1 = new Prova("Prova 1", prazo, Prioridade.ALTA, poo, "P1", 50, "Herança");
        poo.adicionarAtividade(p1);
        p1.lancarNota(4);
        p1.adicionarItem("Herança");
        p1.adicionarItem("Interfaces");
        p1.alternarItem(0, true);

        Prova sub = new Prova("Substitutiva", prazo.plusDays(30), Prioridade.MEDIA, poo, "SUB", 0, "");
        poo.adicionarAtividade(sub);
        sub.tornarSubstitutiva(p1);
        sub.lancarNota(8);

        Trabalho t1 = new Trabalho("Projeto", prazo, Prioridade.MEDIA, poo, "T1", 50, true, "GitHub");
        poo.adicionarAtividade(t1);
        t1.lancarNota(7);

        leitura = new Leitura("Cap. 1", prazo, Prioridade.BAIXA, poo, 100, 40);
        poo.adicionarAtividade(leitura);
        leitura.concluir();

        poo.adicionarBonus(1, t1);
        poo.adicionarBonus(0.5, null);
        poo.setRegraMedia(new MediaPersonalizada("(P1 + T1) / 2", null, poo.getSiglasAvaliacoes()));
        poo.lancarNotaExame(6);

        mediaAntes = poo.calcularMediaAtual();
    }

    private void salvar() throws ArquivoCorrompidoException {
        persistencia.salvarTudo(List.of(semestre), configuracao, Set.of("chave-lida"), null);
    }

    /** Carrega com uma instância nova, como se o programa tivesse sido reaberto. */
    private Disciplina recarregarPoo() throws ArquivoCorrompidoException {
        List<Semestre> lidos = new PersistenciaCSV(dir).carregarSemestres();
        assertEquals(1, lidos.size());
        return lidos.get(0).buscarDisciplina("MC322");
    }

    // ------------------------------------------------------------------ salvar e carregar

    @Test
    void salvarCriaOsArquivos() throws Exception {
        salvar();
        assertTrue(Files.exists(dir.resolve("semestres.csv")));
        assertTrue(Files.exists(dir.resolve("atividades.csv")));
        assertEquals(4, Files.readAllLines(dir.resolve("atividades.csv")).size());
    }

    @Test
    void semestreEDisciplinaVoltamIguais() throws Exception {
        salvar();
        List<Semestre> lidos = new PersistenciaCSV(dir).carregarSemestres();

        Semestre s = lidos.get(0);
        assertEquals(semestre.getId(), s.getId());
        assertEquals(2026, s.getAno());
        assertEquals(LocalDate.of(2026, 9, 30), s.getDataLimiteTrancamento());

        Disciplina d = s.buscarDisciplina("MC322");
        assertNotNull(d);
        assertSame(s, d.getSemestre());
        assertEquals("POO", d.getNome());
        assertEquals(6.0, d.getNotaExame(), 0.001);
    }

    @Test
    void horariosEFaltasVoltam() throws Exception {
        salvar();
        Disciplina d = recarregarPoo();

        assertEquals(1, d.getHorarios().size());
        HorarioAula h = d.getHorarios().get(0);
        assertEquals(DiaSemana.TERCA, h.getDiaSemana());
        assertEquals("CB01", h.getSala());
        assertEquals(2, d.calcularTotalFaltasUsadas());
    }

    @Test
    void atividadesVoltamComOTipoCerto() throws Exception {
        salvar();
        Disciplina d = recarregarPoo();

        assertEquals(4, d.getAtividades().size());
        Prova p1 = assertInstanceOf(Prova.class, d.buscarAvaliacao("P1"));
        assertEquals(4.0, p1.getNota(), 0.001);
        assertEquals("Herança", p1.getConteudo());
        assertInstanceOf(Trabalho.class, d.buscarAvaliacao("T1"));

        Leitura l = (Leitura) d.getAtividades().stream().filter(a -> a instanceof Leitura).findFirst().orElseThrow();
        assertEquals(40, l.getPaginasLidas());
        assertTrue(l.isMarcadaComoConcluida());
    }

    @Test
    void checklistVolta() throws Exception {
        salvar();
        Prova p1 = (Prova) recarregarPoo().buscarAvaliacao("P1");

        assertEquals(2, p1.getChecklist().size());
        assertTrue(p1.getChecklist().get(0).isConcluido());
        assertFalse(p1.getChecklist().get(1).isConcluido());
    }

    @Test
    void relacionamentoDaSubstitutivaEhRefeito() throws Exception {
        salvar();
        Disciplina d = recarregarPoo();

        Prova sub = (Prova) d.buscarAvaliacao("SUB");
        assertTrue(sub.isSubstitutiva());
        // Aponta para o objeto P1 carregado, e não para uma cópia.
        assertSame(d.buscarAvaliacao("P1"), sub.getProvaSubstituida());
    }

    @Test
    void bonusERegraDeMediaVoltam() throws Exception {
        salvar();
        Disciplina d = recarregarPoo();

        assertEquals(2, d.getBonus().size());
        assertSame(d.buscarAvaliacao("T1"), d.getBonus().get(0).getAlvo());
        assertTrue(d.getBonus().get(1).aplicaNaNotaFinal());
        MediaPersonalizada regra = assertInstanceOf(MediaPersonalizada.class, d.getRegraMedia());
        assertEquals("(P1 + T1) / 2", regra.getFormula());
    }

    @Test
    void mediaCalculadaDepoisDeCarregarEhAMesma() throws Exception {
        salvar();
        assertEquals(mediaAntes, recarregarPoo().calcularMediaAtual(), 0.001);
    }

    @Test
    void configuracaoENotificacoesLidasVoltam() throws Exception {
        configuracao.setIdSemestreAtivo(semestre.getId());
        salvar();
        PersistenciaCSV outra = new PersistenciaCSV(dir);

        Configuracao cfg = outra.carregarConfiguracao();
        assertEquals(5, cfg.getDiasAntecedenciaAviso());
        assertEquals(semestre.getId(), cfg.getIdSemestreAtivo());
        assertEquals(Set.of("chave-lida"), outra.carregarNotificacoesLidas());
    }

    @Test
    void salvarDeNovoSubstituiOsDadosAntigos() throws Exception {
        salvar();
        poo.removerAtividade(leitura.getId());
        salvar();

        assertEquals(3, recarregarPoo().getAtividades().size());
    }

    @Test
    void bibliotecaVoltaComPastasEMateriais() throws Exception {
        PastaBiblioteca raiz = new PastaBiblioteca("Biblioteca", persistencia.getDiretorioBiblioteca(), null);
        PastaBiblioteca disc = raiz.resolverCaminho("2026 - 4o semestre/MC322");
        raiz.criarSubpasta("Pasta vazia");
        Path pdf = Files.writeString(dir.resolve("aula.pdf"), "%PDF-1.4");
        MaterialBiblioteca livro = disc.adicionarMaterial(pdf, TipoMaterial.LIVRO, "Java");
        persistencia.salvarTudo(List.of(semestre), configuracao, Set.of(), raiz);

        PastaBiblioteca lida = new PersistenciaCSV(dir).carregarBiblioteca();

        PastaBiblioteca discLida = lida.abrirSubpasta("2026 - 4o semestre").abrirSubpasta("MC322");
        assertEquals(1, discLida.getMateriais().size());
        MaterialBiblioteca m = discLida.getMateriais().get(0);
        assertInstanceOf(Livro.class, m);
        assertEquals(livro.getId(), m.getId());
        assertEquals(livro.getCaminhoArquivoCopia(), m.getCaminhoArquivoCopia());
        assertTrue(Files.exists(m.getCaminhoArquivoCopia()));
        assertNotNull(lida.abrirSubpasta("Pasta vazia"), "pastas vazias também voltam");
    }

    @Test
    void pastaDeDadosMovidaContinuaAchandoOsPdfs() throws Exception {
        Path antiga = dir.resolve("antiga");
        PersistenciaCSV p = new PersistenciaCSV(antiga);
        PastaBiblioteca raiz = new PastaBiblioteca("Biblioteca", p.getDiretorioBiblioteca(), null);
        Path pdf = Files.writeString(dir.resolve("aula.pdf"), "%PDF-1.4");
        raiz.criarSubpasta("MC322").adicionarMaterial(pdf, TipoMaterial.APOSTILA, "Aula");
        p.salvarTudo(List.of(), configuracao, Set.of(), raiz);

        // O usuário move a pasta de dados inteira para outro lugar.
        Path nova = Files.move(antiga, dir.resolve("nova"));
        PastaBiblioteca lida = new PersistenciaCSV(nova).carregarBiblioteca();

        MaterialBiblioteca m = lida.abrirSubpasta("MC322").getMateriais().get(0);
        assertTrue(m.getCaminhoArquivoCopia().startsWith(nova));
        assertTrue(Files.exists(m.getCaminhoArquivoCopia()));
    }

    // ------------------------------------------------------------------ situações de erro

    @Test
    void pastaSemArquivosCarregaVazioSemErro() throws Exception {
        PersistenciaCSV nova = new PersistenciaCSV(dir.resolve("nao-existe"));

        assertTrue(nova.carregarSemestres().isEmpty());
        assertEquals(3, nova.carregarConfiguracao().getDiasAntecedenciaAviso());
        assertTrue(nova.getAvisos().isEmpty());
    }

    @Test
    void criarArquivosIniciaisCriaTudoVazio() throws Exception {
        persistencia.criarPastaEArquivosIniciais();

        assertTrue(Files.isDirectory(persistencia.getDiretorioBiblioteca()));
        assertTrue(Files.exists(dir.resolve("config.csv")));
        assertEquals(0, Files.size(dir.resolve("semestres.csv")));
    }

    @Test
    void linhaCorrompidaEhPuladaEORestoEhCarregado() throws Exception {
        salvar();
        acrescentar("semestres.csv", "lixo;sem;sentido");
        acrescentar("atividades.csv", "id-x;MC322;nada;que;preste");

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        List<Semestre> lidos = outra.carregarSemestres();

        assertEquals(1, lidos.size());
        assertEquals(4, lidos.get(0).buscarDisciplina("MC322").getAtividades().size());
        assertEquals(2, outra.getAvisos().size());
    }

    @Test
    void dadoQueQuebraRegraDoDominioEhRecusado() throws Exception {
        salvar();
        // Falta com 50 aulas: o RegistroFalta só aceita de 1 a 12.
        acrescentar("faltas.csv", Csv.juntar(semestre.getId(), "MC322", "id-falta", "2026-09-10", 50));

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        Disciplina d = outra.carregarSemestres().get(0).buscarDisciplina("MC322");

        assertEquals(2, d.calcularTotalFaltasUsadas());
        assertEquals(1, outra.getAvisos().size());
        assertTrue(outra.getAvisos().get(0).startsWith("faltas.csv"));
    }

    @Test
    void linhaDeDisciplinaInexistenteGeraAviso() throws Exception {
        salvar();
        acrescentar("horarios.csv", Csv.juntar(semestre.getId(), "MC999", "id-h", "SEGUNDA", "08:00", "10:00", ""));

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        outra.carregarSemestres();

        assertEquals(1, outra.getAvisos().size());
        assertTrue(outra.getAvisos().get(0).contains("disciplina inexistente"));
    }

    @Test
    void regraDeMediaInvalidaMantemAAritmetica() throws Exception {
        salvar();
        Files.writeString(dir.resolve("regras.csv"), Csv.juntar(semestre.getId(), "MC322", "PERSONALIZADA", "(P1 +"));

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        Disciplina d = outra.carregarSemestres().get(0).buscarDisciplina("MC322");

        assertInstanceOf(MediaAritmetica.class, d.getRegraMedia());
        assertFalse(outra.getAvisos().isEmpty());
    }

    @Test
    void formulaComSiglaQueSumiuGeraAvisoMasEhMantida() throws Exception {
        salvar();
        Files.writeString(dir.resolve("regras.csv"), Csv.juntar(semestre.getId(), "MC322", "PERSONALIZADA", "(P1 + P7) / 2"));

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        Disciplina d = outra.carregarSemestres().get(0).buscarDisciplina("MC322");

        assertInstanceOf(MediaPersonalizada.class, d.getRegraMedia());
        assertEquals(1, outra.getAvisos().size());
        assertTrue(outra.getAvisos().get(0).contains("P7"));
    }

    @Test
    void configuracaoComValoresForaDaRegraUsaValoresPadrao() throws Exception {
        // Média de exame (6) maior que a de aprovação (5): não é permitido.
        Files.writeString(dir.resolve("config.csv"), "3;5.0;6.0;");

        Configuracao cfg = persistencia.carregarConfiguracao();

        assertEquals(5.0, cfg.getMediaMinimaAprovacao(), 0.001);
        assertEquals(2.5, cfg.getMediaMinimaExame(), 0.001);
        assertEquals(1, persistencia.getAvisos().size());
    }

    @Test
    void arquivoQueNaoEstaEmUtf8GeraAviso() throws Exception {
        salvar();
        // "Cálculo" gravado em ISO-8859-1, como o Excel faria no Windows.
        String linha = Csv.juntar(semestre.getId(), "MA111", "Cálculo", "Ana", 6, false, "");
        Files.write(dir.resolve("disciplinas.csv"), (linha + "\n").getBytes(StandardCharsets.ISO_8859_1),
                StandardOpenOption.APPEND);

        PersistenciaCSV outra = new PersistenciaCSV(dir);
        List<Semestre> lidos = outra.carregarSemestres();

        assertNotNull(lidos.get(0).buscarDisciplina("MA111"), "a linha é carregada mesmo assim");
        assertTrue(outra.getAvisos().stream().anyMatch(a -> a.contains("UTF-8")));
    }

    @Test
    void configuracaoCorrompidaUsaValoresPadrao() throws Exception {
        Files.writeString(dir.resolve("config.csv"), "abc;def;ghi");

        Configuracao cfg = persistencia.carregarConfiguracao();

        assertEquals(3, cfg.getDiasAntecedenciaAviso());
        assertEquals(1, persistencia.getAvisos().size());
    }

    @Test
    void falhaDeGravacaoLancaArquivoCorrompido() throws Exception {
        // O "diretório" de dados é, na verdade, um arquivo: não dá para gravar dentro dele.
        Path arquivo = Files.writeString(dir.resolve("sou-um-arquivo"), "x");
        PersistenciaCSV invalida = new PersistenciaCSV(arquivo);

        assertThrows(ArquivoCorrompidoException.class,
                () -> invalida.salvarTudo(List.of(semestre), configuracao, Set.of(), null));
    }

    @Test
    void falhaDeLeituraLancaArquivoCorrompido() throws Exception {
        // semestres.csv é uma pasta: a leitura falha.
        Files.createDirectories(dir.resolve("semestres.csv"));

        assertThrows(ArquivoCorrompidoException.class, () -> persistencia.carregarSemestres());
    }

    @Test
    void falhaAoSalvarNaoMisturaArquivosNovosEAntigos() throws Exception {
        salvar();
        // Muda dois dados que vão para arquivos diferentes (config.csv e atividades.csv)...
        configuracao.setDiasAntecedenciaAviso(9);
        poo.removerAtividade(leitura.getId());
        // ...e impede a gravação do último arquivo (biblioteca.csv) com uma pasta no lugar do temporário.
        Files.createDirectories(dir.resolve("biblioteca.csv.tmp").resolve("bloqueio"));

        assertThrows(ArquivoCorrompidoException.class, this::salvar);

        // Nenhum arquivo foi trocado: os dados continuam todos na versão antiga.
        PersistenciaCSV outra = new PersistenciaCSV(dir);
        assertEquals(5, outra.carregarConfiguracao().getDiasAntecedenciaAviso());
        assertEquals(4, recarregarPoo().getAtividades().size());
    }

    private void acrescentar(String arquivo, String linha) throws Exception {
        Files.writeString(dir.resolve(arquivo), linha + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.APPEND);
    }
}
