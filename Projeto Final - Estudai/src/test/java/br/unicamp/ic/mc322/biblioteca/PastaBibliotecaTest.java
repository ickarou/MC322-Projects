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
        disc.adicionarMaterial(pdf, "LIVRO", "POO");

        raiz.removerSubpasta(disc);

        assertFalse(Files.exists(disc.getCaminhoAtual()));
        assertNull(raiz.abrirSubpasta("MC322"));
    }

    // ------------------------------------------------------------------ materiais

    @Test
    void adicionarMaterialCopiaOPdfParaAPasta() throws Exception {
        PastaBiblioteca disc = raiz.criarSubpasta("MC322");

        MaterialBiblioteca m = disc.adicionarMaterial(pdf, "livro", "Java");

        assertInstanceOf(Livro.class, m);
        assertTrue(Files.exists(m.getCaminhoArquivoCopia()));
        assertEquals(disc.getCaminhoAtual(), m.getCaminhoArquivoCopia().getParent());
        assertEquals(pdf, m.getCaminhoArquivoOriginal());
        assertTrue(Files.exists(pdf), "o arquivo original do usuário continua lá");
    }

    @Test
    void mesmoArquivoDuasVezesGanhaNomeDiferente() throws Exception {
        MaterialBiblioteca a = raiz.adicionarMaterial(pdf, "APOSTILA", "A");
        MaterialBiblioteca b = raiz.adicionarMaterial(pdf, "APOSTILA", "B");

        assertNotEquals(a.getCaminhoArquivoCopia(), b.getCaminhoArquivoCopia());
        assertEquals("aula (2).pdf", b.getCaminhoArquivoCopia().getFileName().toString());
    }

    @Test
    void tipoDesconhecidoNaoDeixaCopiaPerdida() {
        assertThrows(ArquivoPdfInvalidoException.class, () -> raiz.adicionarMaterial(pdf, "REVISTA", "X"));
        assertTrue(raiz.getMateriais().isEmpty());
        assertFalse(Files.exists(raiz.getCaminhoAtual().resolve("aula.pdf")));
    }

    @Test
    void arquivoQueNaoEhPdfEhRecusado() throws Exception {
        Path falso = Files.writeString(tmp.resolve("falso.pdf"), "texto qualquer");
        assertThrows(ArquivoPdfInvalidoException.class, () -> raiz.adicionarMaterial(falso, "LIVRO", "X"));
        assertTrue(raiz.getMateriais().isEmpty());
    }

    @Test
    void listarMateriaisComFiltroDeTipo() throws Exception {
        raiz.adicionarMaterial(pdf, "LIVRO", "L");
        raiz.adicionarMaterial(pdf, "LISTA", "E1");
        raiz.adicionarMaterial(pdf, "LISTA", "E2");

        assertEquals(3, raiz.listarMateriais(null).size());
        assertEquals(2, raiz.listarMateriais("lista").size());
        assertEquals(0, raiz.listarMateriais("APOSTILA").size());
    }

    @Test
    void removerMaterialApagaACopia() throws Exception {
        MaterialBiblioteca m = raiz.adicionarMaterial(pdf, "LIVRO", "L");

        raiz.removerMaterial(m);

        assertTrue(raiz.getMateriais().isEmpty());
        assertFalse(Files.exists(m.getCaminhoArquivoCopia()));
    }
}
