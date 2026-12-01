package br.unicamp.ic.mc322.exceptions;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** As exceções do projeto formam uma hierarquia com EstudaiException no topo. */
class ExcecoesTest {

    @Test
    void todasAsExcecoesPodemSerTratadasPelaClasseBase() {
        List<EstudaiException> excecoes = List.of(
                new ArquivoCorrompidoException("a"),
                new ArquivoPdfInvalidoException("b"),
                new AtividadeNaoEncontradaException("c"),
                new ConflitoDeHorarioException("d"),
                new DadoInvalidoException("e"),
                new FormulaInvalidaException("f"),
                new NotaInvalidaException("g"),
                new PrazoInvalidoException("h"));

        for (EstudaiException e : excecoes) {
            assertInstanceOf(Exception.class, e);   // são checadas: o compilador obriga a tratar
            assertFalse(e.getMessage().isEmpty());
        }
    }

    @Test
    void mensagemEhPreservada() {
        EstudaiException e = assertThrows(EstudaiException.class, () -> {
            throw new NotaInvalidaException("A nota deve ficar entre 0 e 10.");
        });
        assertEquals("A nota deve ficar entre 0 e 10.", e.getMessage());
        assertInstanceOf(NotaInvalidaException.class, e);
    }
}
