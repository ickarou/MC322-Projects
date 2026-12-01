package br.unicamp.ic.mc322.biblioteca;

import br.unicamp.ic.mc322.exceptions.ArquivoPdfInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da árvore de pastas da biblioteca. Tudo acontece numa pasta temporária. */
class PastaBibliotecaTest {

    @TempDir
    Path tmp;

    private PastaBiblioteca raiz;
    private Path pdf;

    @BeforeEach
    void preparar() throws Exception {
        raiz = new PastaBiblioteca("Biblioteca", tmp.resolve("biblioteca"), null);
        pdf = Files.writeString(tmp.resolve("aula.pdf"), "%PDF-1.4 conteúdo");
    }

    // ------------------------------------------------------------------ pastas

    @Test
    void criarSubpastaCriaODiretorio() {
        PastaBiblioteca sem = raiz.criarSubpasta("2026 - 4o semestre");

        assertTrue(Files.isDirectory(sem.getCaminhoAtual()));
        assertSame(raiz, sem.getPastaPai());
        assertSame(sem, raiz.abrirSubpasta("2026 - 4o semestre"));
    }

    @Test
    void criarSubpastaRepetidaDevolveAMesma() {
        PastaBiblioteca a = raiz.criarSubpasta("MC322");
        PastaBiblioteca b = raiz.criarSubpasta("mc322");
        assertSame(a, b);
        assertEquals(1, raiz.getSubpastas().size());
    }

    @Test
    void nomeDaPastaFicaSemAcentosNemCaracteresProibidos() {
        assertEquals("2026 - 4o semestre", PastaBiblioteca.nomeSeguro("2026 – 4º semestre"));
        assertEquals("Calculo-I", PastaBiblioteca.nomeSeguro("Cálculo/I"));
    }

    @Test
    void caminhoLogicoAPartirDaRaiz() {
        PastaBiblioteca disc = raiz.resolverCaminho("2026 - 4o semestre/MC322");

        assertEquals("2026 - 4o semestre/MC322", disc.getCaminhoLogico());
        assertEquals("", raiz.getCaminhoLogico());
        assertSame(disc, raiz.abrirSubpasta("2026 - 4o semestre").abrirSubpasta("MC322"));
    }

    @Test
    void voltarNaRaizContinuaNaRaiz() {
        assertSame(raiz, raiz.voltarPastaPai());
        assertSame(raiz, raiz.criarSubpasta("A").voltarPastaPai());
    }

    @Test
    void removerSubpastaApagaOsArquivos() throws Exception {
        PastaBiblioteca disc = raiz.criarSubpasta("MC322");
        disc.adicionarMaterial(pdf, TipoMaterial.LIVRO, "POO");

        raiz.removerSubpasta(disc);

        assertFalse(Files.exists(disc.getCaminhoAtual()));
        assertNull(raiz.abrirSubpasta("MC322"));
    }

    @Test
    void renomearSubpastaLevaOsPdfsJunto() throws Exception {
        PastaBiblioteca antiga = raiz.criarSubpasta("MC322");
        MaterialBiblioteca m = antiga.adicionarMaterial(pdf, TipoMaterial.APOSTILA, "Aula");

        PastaBiblioteca nova = raiz.renomearSubpasta(antiga, "MC323");

        assertEquals("MC323", nova.getNome());
        assertNull(raiz.abrirSubpasta("MC322"));
        assertFalse(Files.exists(antiga.getCaminhoAtual()));
        assertTrue(nova.getMateriais().contains(m));
        assertTrue(Files.exists(m.getCaminhoArquivoCopia()));
        assertEquals(nova.getCaminhoAtual(), m.getCaminhoArquivoCopia().getParent());
    }

    @Test
    void renomearPastaDeOutroLugarEhRecusado() {
        PastaBiblioteca sem = raiz.criarSubpasta("2026");
        PastaBiblioteca disc = sem.criarSubpasta("MC322");
        assertThrows(IllegalArgumentException.class, () -> raiz.renomearSubpasta(disc, "X"));
    }

    // ------------------------------------------------------------------ materiais

    @Test
    void adicionarMaterialCopiaOPdfParaAPasta() throws Exception {
        PastaBiblioteca disc = raiz.criarSubpasta("MC322");

        MaterialBiblioteca m = disc.adicionarMaterial(pdf, TipoMaterial.LIVRO, "Java");

        assertInstanceOf(Livro.class, m);
        assertTrue(Files.exists(m.getCaminhoArquivoCopia()));
        assertEquals(disc.getCaminhoAtual(), m.getCaminhoArquivoCopia().getParent());
        assertEquals(pdf, m.getCaminhoArquivoOriginal());
        assertTrue(Files.exists(pdf), "o arquivo original do usuário continua lá");
    }

    @Test
    void criaOMaterialDoTipoPedido() throws Exception {
        assertInstanceOf(Apostila.class, raiz.adicionarMaterial(pdf, TipoMaterial.APOSTILA, "A"));
        assertInstanceOf(ListaExercicios.class, raiz.adicionarMaterial(pdf, TipoMaterial.LISTA, "L"));
    }

    @Test
    void mesmoArquivoDuasVezesGanhaNomeDiferente() throws Exception {
        MaterialBiblioteca a = raiz.adicionarMaterial(pdf, TipoMaterial.APOSTILA, "A");
        MaterialBiblioteca b = raiz.adicionarMaterial(pdf, TipoMaterial.APOSTILA, "B");

        assertNotEquals(a.getCaminhoArquivoCopia(), b.getCaminhoArquivoCopia());
        assertEquals("aula (2).pdf", b.getCaminhoArquivoCopia().getFileName().toString());
    }

    @Test
    void semTipoNaoAdicionaNemCopia() {
        assertThrows(ArquivoPdfInvalidoException.class, () -> raiz.adicionarMaterial(pdf, null, "X"));
        assertTrue(raiz.getMateriais().isEmpty());
        assertFalse(Files.exists(raiz.getCaminhoAtual().resolve("aula.pdf")));
    }

    @Test
    void arquivoQueNaoEhPdfEhRecusado() throws Exception {
        Path doc = Files.writeString(tmp.resolve("trabalho.docx"), "texto qualquer");
        assertThrows(ArquivoPdfInvalidoException.class, () -> raiz.adicionarMaterial(doc, TipoMaterial.LIVRO, "X"));
        assertTrue(raiz.getMateriais().isEmpty());
    }

    @Test
    void listarMateriaisComFiltroDeTipo() throws Exception {
        raiz.adicionarMaterial(pdf, TipoMaterial.LIVRO, "L");
        raiz.adicionarMaterial(pdf, TipoMaterial.LISTA, "E1");
        raiz.adicionarMaterial(pdf, TipoMaterial.LISTA, "E2");

        assertEquals(3, raiz.listarMateriais(null).size());
        assertEquals(2, raiz.listarMateriais(TipoMaterial.LISTA).size());
        assertEquals(0, raiz.listarMateriais(TipoMaterial.APOSTILA).size());
    }

    @Test
    void removerMaterialApagaACopia() throws Exception {
        MaterialBiblioteca m = raiz.adicionarMaterial(pdf, TipoMaterial.LIVRO, "L");

        raiz.removerMaterial(m);

        assertTrue(raiz.getMateriais().isEmpty());
        assertFalse(Files.exists(m.getCaminhoArquivoCopia()));
    }
}
