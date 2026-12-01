package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ItemChecklistTest {

    @Test
    void novoItemComecaDesmarcado() throws Exception {
        ItemChecklist item = new ItemChecklist("  Revisar herança  ");
        assertEquals("Revisar herança", item.getDescricao());
        assertFalse(item.isConcluido());
    }

    @Test
    void marcarEDesmarcar() throws Exception {
        ItemChecklist item = new ItemChecklist("Revisar herança");
        item.marcar();
        assertTrue(item.isConcluido());
        item.desmarcar();
        assertFalse(item.isConcluido());
    }

    @Test
    void recusaDescricaoVazia() {
        assertThrows(DadoInvalidoException.class, () -> new ItemChecklist(""));
        assertThrows(DadoInvalidoException.class, () -> new ItemChecklist(null));
    }
}
