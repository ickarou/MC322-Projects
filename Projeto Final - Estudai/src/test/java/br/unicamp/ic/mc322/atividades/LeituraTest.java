package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LeituraTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 12, 1);

    private Disciplina disciplina;

    @BeforeEach
    void preparar() throws Exception {
        disciplina = new Disciplina("MC322", "POO", "Marcelo", 4);
    }

    @Test
    void progressoEhPaginasLidasSobreTotal() throws Exception {
        Leitura l = new Leitura("Cap. 1", PRAZO, Prioridade.MEDIA, disciplina, 40, 10);
        assertEquals(0.25, l.calcularProgresso(), 0.001);
        assertEquals(TipoAtividade.LEITURA, l.getTipoAtividade());
    }

    @Test
    void lerTodasAsPaginasEncerraALeitura() throws Exception {
        Leitura l = new Leitura("Cap. 1", PRAZO, Prioridade.MEDIA, disciplina, 40, 10);
        assertFalse(l.estaEncerrada());

        l.atualizarPaginasLidas(40);
        assertTrue(l.estaEncerrada());
        assertEquals(1.0, l.calcularProgresso(), 0.001);
    }

    @Test
    void recusaTotalDePaginasZero() {
        assertThrows(DadoInvalidoException.class, () -> new Leitura("Cap.", PRAZO, Prioridade.MEDIA, disciplina, 0, 0));
    }

    @Test
    void recusaPaginasLidasMaiorQueTotal() {
        assertThrows(DadoInvalidoException.class, () -> new Leitura("Cap.", PRAZO, Prioridade.MEDIA, disciplina, 10, 11));
    }

    @Test
    void atualizarPaginasTrocaOsDoisValoresJuntos() throws Exception {
        Leitura l = new Leitura("Cap. 1", PRAZO, Prioridade.MEDIA, disciplina, 40, 30);
        l.atualizarPaginas(20, 5);   // total menor que as lidas antigas: só funciona trocando os dois juntos
        assertEquals(20, l.getTotalPaginas());
        assertEquals(5, l.getPaginasLidas());

        assertThrows(DadoInvalidoException.class, () -> l.atualizarPaginas(10, 11));
        assertEquals(20, l.getTotalPaginas());   // nada mudou
        assertEquals(5, l.getPaginasLidas());
    }

    @Test
    void atualizarComValorInvalidoMantemOValorAnterior() throws Exception {
        Leitura l = new Leitura("Cap. 1", PRAZO, Prioridade.MEDIA, disciplina, 40, 10);
        assertThrows(DadoInvalidoException.class, () -> l.atualizarPaginasLidas(-1));
        assertEquals(10, l.getPaginasLidas());
    }

    @Test
    void totalNaoPodeFicarMenorQueAsPaginasJaLidas() throws Exception {
        Leitura l = new Leitura("Cap. 1", PRAZO, Prioridade.MEDIA, disciplina, 40, 30);
        assertThrows(DadoInvalidoException.class, () -> l.setTotalPaginas(20));
        assertEquals(40, l.getTotalPaginas());

        l.setTotalPaginas(60);
        assertEquals(0.5, l.calcularProgresso(), 0.001);
    }
}
