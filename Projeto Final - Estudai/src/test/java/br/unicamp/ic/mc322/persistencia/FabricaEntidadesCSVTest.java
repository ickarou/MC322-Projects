package br.unicamp.ic.mc322.persistencia;

import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.atividades.Trabalho;
import br.unicamp.ic.mc322.biblioteca.Apostila;
import br.unicamp.ic.mc322.biblioteca.Livro;
import br.unicamp.ic.mc322.biblioteca.MaterialBiblioteca;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.medias.MediaAritmetica;
import br.unicamp.ic.mc322.medias.MediaGeometrica;
import br.unicamp.ic.mc322.medias.MediaPersonalizada;
import br.unicamp.ic.mc322.medias.MediaPonderada;
import br.unicamp.ic.mc322.medias.RegraMedia;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da fábrica que recria objetos (do tipo certo) a partir de linhas CSV (padrão Factory). */
class FabricaEntidadesCSVTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 10, 15);

    private FabricaEntidadesCSV fabrica;
    private Disciplina disciplina;

    @BeforeEach
    void preparar() throws Exception {
        fabrica = new FabricaEntidadesCSV();
        disciplina = new Disciplina("MC322", "POO", "Marcelo", 4);
    }

    // ------------------------------------------------------------------ atividades

    @Test
    void recriaTrabalhoComOsMesmosDados() throws Exception {
        Trabalho original = new Trabalho("Projeto", PRAZO, Prioridade.ALTA, disciplina, "T1", 40, true, "GitHub");
        original.lancarNota(9);

        Atividade lida = fabrica.criarAtividadeDeCSV(original.toCSV(), disciplina);

        Trabalho t = assertInstanceOf(Trabalho.class, lida);
        assertEquals(original.getId(), t.getId());
        assertEquals("Projeto", t.getTitulo());
        assertEquals(PRAZO, t.getPrazo());
        assertEquals(Prioridade.ALTA, t.getPrioridade());
        assertEquals("T1", t.getSigla());
        assertEquals(40, t.getPeso(), 0.001);
        assertEquals(9.0, t.getNota(), 0.001);
        assertTrue(t.isEmGrupo());
        assertEquals("GitHub", t.getLocalEntrega());
    }

    @Test
    void recriaLeituraConcluidaPeloUsuario() throws Exception {
        Leitura original = new Leitura("Cap. 1", PRAZO, Prioridade.BAIXA, disciplina, 50, 20);
        original.concluir();

        Leitura l = assertInstanceOf(Leitura.class, fabrica.criarAtividadeDeCSV(original.toCSV(), disciplina));

        assertEquals(50, l.getTotalPaginas());
        assertEquals(20, l.getPaginasLidas());
        assertTrue(l.isMarcadaComoConcluida());
    }

    @Test
    void recriaProvaELeASiglaDaSubstituida() throws Exception {
        Prova p1 = new Prova("P1", PRAZO, Prioridade.MEDIA, disciplina, "P1", 50, "");
        disciplina.adicionarAtividade(p1);
        Prova sub = new Prova("Sub", PRAZO, Prioridade.MEDIA, disciplina, "SUB", 0, "Tudo");
        sub.tornarSubstitutiva(p1);

        String linha = sub.toCSV();
        Prova lida = assertInstanceOf(Prova.class, fabrica.criarAtividadeDeCSV(linha, disciplina));

        assertEquals("Tudo", lida.getConteudo());
        assertEquals("P1", fabrica.siglaSubstituidaDeCSV(linha));
        assertEquals("", fabrica.siglaSubstituidaDeCSV(p1.toCSV()));
    }

    @Test
    void tipoDeAtividadeDesconhecidoLancaArquivoCorrompido() {
        String linha = "id1;PALESTRA;Titulo;2026-10-15;MEDIA;PENDENTE";
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarAtividadeDeCSV(linha, disciplina));
    }

    @Test
    void linhaIncompletaLancaArquivoCorrompido() {
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarAtividadeDeCSV("id1;LEITURA", disciplina));
    }

    @Test
    void valorForaDaRegraDoDominioLancaArquivoCorrompido() {
        // Nota 15 não é permitida: a fábrica passa pelas mesmas validações do cadastro.
        String linha = "id1;PROVA;P1;2026-10-15;MEDIA;PENDENTE;P1;50;15;;false;";
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarAtividadeDeCSV(linha, disciplina));
    }

    // ------------------------------------------------------------------ regras de média

    @Test
    void regrasDeMediaFazemIdaEVolta() throws Exception {
        assertInstanceOf(MediaAritmetica.class, idaEVolta(new MediaAritmetica()));
        assertInstanceOf(MediaPonderada.class, idaEVolta(new MediaPonderada()));
        assertInstanceOf(MediaGeometrica.class, idaEVolta(new MediaGeometrica()));

        RegraMedia p = idaEVolta(new MediaPersonalizada("(P1 + P2) / 2", "max(MEDIA, EXAME)", null));
        MediaPersonalizada mp = assertInstanceOf(MediaPersonalizada.class, p);
        assertEquals("(P1 + P2) / 2", mp.getFormula());
        assertEquals("max(MEDIA, EXAME)", mp.getFormulaExame());
    }

    private RegraMedia idaEVolta(RegraMedia regra) throws ArquivoCorrompidoException {
        return fabrica.criarRegraMediaDeCSV(fabrica.regraParaCSV(regra));
    }

    @Test
    void regraDesconhecidaLancaArquivoCorrompido() {
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarRegraMediaDeCSV("MODA"));
    }

    @Test
    void formulaInvalidaNoArquivoLancaArquivoCorrompido() {
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarRegraMediaDeCSV("PERSONALIZADA;(P1 +"));
    }

    // ------------------------------------------------------------------ materiais

    /** Pasta onde o material "está": o caminho da cópia é montado a partir dela. */
    private static final Path PASTA = Path.of("dados", "biblioteca", "MC322");

    @Test
    void recriaMaterialDaBiblioteca() throws Exception {
        Livro original = new Livro("Java", Path.of("antiga", "java.pdf"), "Deitel", 10);
        original.setCaminhoArquivoOriginal(Path.of("original.pdf"));

        MaterialBiblioteca lido = fabrica.criarMaterialDeCSV(original.toCSV(), PASTA);

        Livro l = assertInstanceOf(Livro.class, lido);
        assertEquals(original.getId(), l.getId());
        assertEquals("Deitel", l.getAutor());
        assertEquals(10, l.getEdicao());
        assertEquals(PASTA.resolve("java.pdf"), l.getCaminhoArquivoCopia());
        assertEquals(Path.of("original.pdf"), l.getCaminhoArquivoOriginal());
        assertEquals(original.getDataAdicao(), l.getDataAdicao());
    }

    @Test
    void recriaApostila() throws Exception {
        Apostila original = new Apostila("Apostila", Path.of("a.pdf"), "Herança");
        Apostila a = assertInstanceOf(Apostila.class, fabrica.criarMaterialDeCSV(original.toCSV(), PASTA));
        assertEquals("Herança", a.getTopicoReferencia());
    }

    @Test
    void tipoDeMaterialDesconhecidoLancaArquivoCorrompido() {
        String linha = "id1;REVISTA;Titulo;a.pdf;;2026-10-15;x";
        assertThrows(ArquivoCorrompidoException.class, () -> fabrica.criarMaterialDeCSV(linha, PASTA));
    }
}
