package br.unicamp.ic.mc322.biblioteca;

import br.unicamp.ic.mc322.exceptions.ArquivoPdfInvalidoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testes dos materiais (Livro, Apostila, ListaExercicios) e da validação de PDF. */
class MaterialBibliotecaTest {

    @TempDir
    Path tmp;

    @Test
    void descricaoDoLivro() {
        Livro l = new Livro("Java: Como Programar", Path.of("java.pdf"), "Deitel", 10);
        assertEquals("Java: Como Programar, de Deitel (10ª ed.)", l.getDescricaoDetalhada());
        assertEquals("LIVRO", l.getTipoMaterial());
    }

    @Test
    void descricaoDaApostila() {
        Apostila a = new Apostila("Apostila POO", Path.of("poo.pdf"), "Herança");
        assertEquals("Apostila POO – Herança", a.getDescricaoDetalhada());
        assertEquals("APOSTILA", a.getTipoMaterial());
    }

    @Test
    void descricaoDaLista() {
        ListaExercicios l = new ListaExercicios("Exercícios", Path.of("lista.pdf"), 3, true);
        assertEquals("Lista 3 – Exercícios (com gabarito)", l.getDescricaoDetalhada());
        assertEquals("LISTA", l.getTipoMaterial());
    }

    @Test
    void semTituloUsaONomeDoArquivo() {
        Livro l = new Livro("  ", Path.of("calculo.pdf"), "", 0);
        assertEquals("calculo.pdf", l.getTitulo());
        assertEquals("calculo.pdf", l.getDescricaoDetalhada());
    }

    @Test
    void materiaisSaoPolimorficos() {
        List<MaterialBiblioteca> materiais = List.of(
                new Livro("L", Path.of("l.pdf"), "", 0),
                new Apostila("A", Path.of("a.pdf"), ""),
                new ListaExercicios("E", Path.of("e.pdf"), 0, false));
        assertEquals(List.of("LIVRO", "APOSTILA", "LISTA"),
                materiais.stream().map(MaterialBiblioteca::getTipoMaterial).toList());
    }

    // ------------------------------------------------------------------ validação de PDF

    @Test
    void aceitaPdfValido() throws Exception {
        Path pdf = Files.writeString(tmp.resolve("aula.pdf"), "%PDF-1.4 conteúdo");
        assertDoesNotThrow(() -> MaterialBiblioteca.validarPdf(pdf));
    }

    @Test
    void recusaArquivoInexistente() {
        assertThrows(ArquivoPdfInvalidoException.class, () -> MaterialBiblioteca.validarPdf(tmp.resolve("nao.pdf")));
    }

    @Test
    void recusaExtensaoDiferenteDePdf() throws Exception {
        Path txt = Files.writeString(tmp.resolve("aula.txt"), "%PDF-1.4");
        assertThrows(ArquivoPdfInvalidoException.class, () -> MaterialBiblioteca.validarPdf(txt));
    }

    @Test
    void recusaArquivoQueNaoComecaComAssinaturaPdf() throws Exception {
        Path falso = Files.writeString(tmp.resolve("falso.pdf"), "não sou um pdf");
        assertThrows(ArquivoPdfInvalidoException.class, () -> MaterialBiblioteca.validarPdf(falso));
    }

    @Test
    void apagarCopiaRemoveOArquivo() throws Exception {
        Path pdf = Files.writeString(tmp.resolve("aula.pdf"), "%PDF-1.4");
        Apostila a = new Apostila("Aula", pdf, "");

        a.apagarCopiaDisco();

        assertFalse(Files.exists(pdf));
    }
}
