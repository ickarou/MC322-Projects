package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.StatusAtividade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TrabalhoTest {

    private static final LocalDate PRAZO = LocalDate.of(2026, 12, 1);

    private Trabalho trabalho;

    @BeforeEach
    void preparar() throws Exception {
        Disciplina disciplina = new Disciplina("MC322", "POO", "Marcelo", 4);
        trabalho = new Trabalho("Projeto Final", PRAZO, Prioridade.ALTA, disciplina, "T1", 30, true, " GitHub ");
    }

    @Test
    void criaTrabalhoComOsDadosInformados() {
        assertEquals("T1", trabalho.getSigla());
        assertTrue(trabalho.isEmGrupo());
        assertEquals("GitHub", trabalho.getLocalEntrega());
        assertEquals(TipoAtividade.TRABALHO, trabalho.getTipoAtividade());
    }

    @Test
    void localDeEntregaNuloViraTextoVazio() {
        trabalho.setLocalEntrega(null);
        assertEquals("", trabalho.getLocalEntrega());
    }

    @Test
    void etapasConcluidasFazemOTrabalhoFicarEmAndamento() throws Exception {
        trabalho.adicionarItem("Diagrama UML");
        trabalho.adicionarItem("Implementação");
        LocalDate antesDoPrazo = LocalDate.of(2026, 11, 20);
        assertEquals(StatusAtividade.PENDENTE, trabalho.getStatus(antesDoPrazo));

        trabalho.alternarItem(0, true);

        assertEquals(0.5, trabalho.calcularProgresso(), 0.001);
        assertEquals(StatusAtividade.EM_ANDAMENTO, trabalho.getStatus(antesDoPrazo));
    }

    @Test
    void trabalhoEhAvaliavel() throws Exception {
        Avaliavel a = trabalho;   // polimorfismo: usado pelas regras de média
        trabalho.lancarNota(9);

        assertTrue(a.possuiNotaLancada());
        assertEquals(9.0, a.getNota(), 0.001);
        assertEquals(30.0, a.getPeso(), 0.001);
    }
}
