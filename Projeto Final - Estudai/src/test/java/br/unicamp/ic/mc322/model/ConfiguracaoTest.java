package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfiguracaoTest {

    @Test
    void comecaComValoresPadrao() {
        Configuracao c = new Configuracao();
        assertEquals(3, c.getDiasAntecedenciaAviso());
        assertEquals(5.0, c.getMediaMinimaAprovacao(), 0.001);
        assertEquals(2.5, c.getMediaMinimaExame(), 0.001);
        assertNull(c.getIdSemestreAtivo());
    }

    @Test
    void alteraAntecedenciaDosAvisos() throws Exception {
        Configuracao c = new Configuracao();
        c.setDiasAntecedenciaAviso(7);
        assertEquals(7, c.getDiasAntecedenciaAviso());
    }

    @Test
    void recusaAntecedenciaForaDoIntervalo() {
        Configuracao c = new Configuracao();
        assertThrows(DadoInvalidoException.class, () -> c.setDiasAntecedenciaAviso(0));   // F41: maior que 0
        assertThrows(DadoInvalidoException.class, () -> c.setDiasAntecedenciaAviso(-1));
        assertThrows(DadoInvalidoException.class, () -> c.setDiasAntecedenciaAviso(61));
        assertEquals(3, c.getDiasAntecedenciaAviso());
    }

    @Test
    void alteraAsMediasMinimas() throws Exception {
        Configuracao c = new Configuracao();
        c.setMediasMinimas(6.0, 3.0);
        assertEquals(6.0, c.getMediaMinimaAprovacao(), 0.001);
        assertEquals(3.0, c.getMediaMinimaExame(), 0.001);
    }

    @Test
    void recusaMediaDeExameMaiorOuIgualAAprovacao() {
        Configuracao c = new Configuracao();
        assertThrows(DadoInvalidoException.class, () -> c.setMediasMinimas(5.0, 5.0));
        assertThrows(DadoInvalidoException.class, () -> c.setMediasMinimas(11.0, 3.0));
        assertEquals(5.0, c.getMediaMinimaAprovacao(), 0.001);
    }

    @Test
    void restaurarComValoresInvalidosNaoAlteraNada() {
        Configuracao c = new Configuracao();
        assertThrows(IllegalArgumentException.class, () -> c.restaurar(99, 5.0, 2.5, null));
        assertEquals(3, c.getDiasAntecedenciaAviso());
    }

    @Test
    void restaurarTrataIdVazioComoNenhumSemestre() {
        Configuracao c = new Configuracao();
        c.restaurar(5, 6.0, 3.0, "  ");
        assertEquals(5, c.getDiasAntecedenciaAviso());
        assertEquals(6.0, c.getMediaMinimaAprovacao(), 0.001);
        assertNull(c.getIdSemestreAtivo());
    }
}
