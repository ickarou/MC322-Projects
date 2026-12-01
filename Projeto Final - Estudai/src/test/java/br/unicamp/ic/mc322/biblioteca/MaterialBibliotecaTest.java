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
        assertEquals(TipoMaterial.LIVRO, l.getTipoMaterial());
    }

    @Test
    void descricaoDaApostila() {
        Apostila a = new Apostila("Apostila POO", Path.of("poo.pdf"), "Herança");
        assertEquals("Apostila POO – Herança", a.getDescricaoDetalhada());
        assertEquals(TipoMaterial.APOSTILA, a.getTipoMaterial());
    }

    @Test
    void descricaoDaLista() {
        ListaExercicios l = new ListaExercicios("Exercícios", Path.of("lista.pdf"), 3, true);
        assertEquals("Lista 3 – Exercícios (com gabarito)", l.getDescricaoDetalhada());
        assertEquals(TipoMaterial.LISTA, l.getTipoMaterial());
    }

    @Test
    void semTituloUsaONomeDoArquivo() {
        Livro l = new Livro("  ", Path.of("calculo.pdf"), "", 0);
        assertEquals("calculo.pdf", l.getTitulo());
        assertEquals("calculo.pdf", l.getDescricaoDetalhada());
    }

    @Test
    void trocarTituloParaVazioVoltaAoNomeDoArquivo() {
        Livro l = new Livro("Cálculo", Path.of("calculo.pdf"), "", 0);
        l.setTitulo("Cálculo I");
        assertEquals("Cálculo I", l.getTitulo());
        l.setTitulo("");
        assertEquals("calculo.pdf", l.getTitulo());
    }

    @Test
    void materiaisSaoPolimorficos() {
        List<MaterialBiblioteca> materiais = List.of(
                new Livro("L", Path.of("l.pdf"), "", 0),
                new Apostila("A", Path.of("a.pdf"), ""),
                new ListaExercicios("E", Path.of("e.pdf"), 0, false));
        assertEquals(List.of(TipoMaterial.LIVRO, TipoMaterial.APOSTILA, TipoMaterial.LISTA),
                materiais.stream().map(MaterialBiblioteca::getTipoMaterial).toList());
    }

    @Test
    void csvGuardaSoONomeDoArquivoDaCopia() {
        Livro l = new Livro("Java", tmp.resolve("sub").resolve("java.pdf"), "", 0);
        String[] campos = l.toCSV().split(";");
        assertEquals("LIVRO", campos[1]);
        assertEquals("java.pdf", campos[3]);
    }

    // ------------------------------------------------------------------ validação de PDF

    @Test
    void aceitaArquivoPdf() throws Exception {
        Path pdf = Files.writeString(tmp.resolve("aula.PDF"), "%PDF-1.4 conteúdo");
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
    void recusaPasta() throws Exception {
        Path pasta = Files.createDirectories(tmp.resolve("pasta.pdf"));
        assertThrows(ArquivoPdfInvalidoException.class, () -> MaterialBiblioteca.validarPdf(pasta));
    }

    @Test
    void apagarCopiaRemoveOArquivo() throws Exception {
        Path pdf = Files.writeString(tmp.resolve("aula.pdf"), "%PDF-1.4");
        Apostila a = new Apostila("Aula", pdf, "");

        a.apagarCopiaDisco();

        assertFalse(Files.exists(pdf));
    }
}
