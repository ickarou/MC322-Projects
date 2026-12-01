package br.unicamp.ic.mc322.model;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.persistencia.Csv;
import br.unicamp.ic.mc322.persistencia.PersistivelCSV;

import java.nio.file.Path;

/** Configurações gerais do aplicativo (F41) e o semestre que estava ativo ao fechar. */
public class Configuracao implements PersistivelCSV {
    public static final double MEDIA_APROVACAO_PADRAO = 5.0;
    public static final double MEDIA_EXAME_PADRAO = 2.5;

    private int diasAntecedenciaAviso = 3;
    private double mediaMinimaAprovacao = MEDIA_APROVACAO_PADRAO;
    private double mediaMinimaExame = MEDIA_EXAME_PADRAO;
    private Path diretorioDados;
    private String idSemestreAtivo;

    public Configuracao() {
        this.diretorioDados = Path.of(System.getProperty("user.home"), "estudai-dados");
    }

    public int getDiasAntecedenciaAviso() {
        return diasAntecedenciaAviso;
    }

    public void setDiasAntecedenciaAviso(int dias) throws DadoInvalidoException {
        validarDias(dias);
        this.diasAntecedenciaAviso = dias;
    }

    public double getMediaMinimaAprovacao() {
        return mediaMinimaAprovacao;
    }

    public double getMediaMinimaExame() {
        return mediaMinimaExame;
    }

    /**
     * F41: médias mínimas. Abaixo de "exame" o aluno reprova direto; de "exame" (exclusive) até
     * "aprovacao" (exclusive) fica de exame. Precisa valer 0 <= exame < aprovacao <= 10.
     */
    public void setMediasMinimas(double aprovacao, double exame) throws DadoInvalidoException {
        validarMedias(aprovacao, exame);
        this.mediaMinimaAprovacao = aprovacao;
        this.mediaMinimaExame = exame;
    }

    /** Escrito com !(...) para que NaN também seja recusado. */
    private static void validarMedias(double aprovacao, double exame) throws DadoInvalidoException {
        if (!(exame >= 0 && exame < aprovacao && aprovacao <= 10)) {
            throw new DadoInvalidoException("As médias precisam valer 0 ≤ exame < aprovação ≤ 10.");
        }
    }

    private static void validarDias(int dias) throws DadoInvalidoException {
        if (dias < 1 || dias > 60) {   // F41: número inteiro maior que 0
            throw new DadoInvalidoException("A antecedência dos avisos deve ficar entre 1 e 60 dias.");
        }
    }

    public Path getDiretorioDados() {
        return diretorioDados;
    }

    public void setDiretorioDados(Path diretorioDados) {
        this.diretorioDados = diretorioDados;
    }

    public String getIdSemestreAtivo() {
        return idSemestreAtivo;
    }

    public void setIdSemestreAtivo(String idSemestreAtivo) {
        this.idSemestreAtivo = idSemestreAtivo;
    }

    @Override
    public String toCSV() {
        return Csv.juntar(diasAntecedenciaAviso, mediaMinimaAprovacao, mediaMinimaExame, idSemestreAtivo);
    }

    /**
     * Usado pela persistência ao ler config.csv. Valores inválidos (arquivo editado à mão, por exemplo)
     * são recusados com IllegalArgumentException, e nada é alterado: a persistência avisa e fica com o padrão.
     */
    public void restaurar(int dias, double aprovacao, double exame, String idAtivo) {
        try {
            validarDias(dias);
            validarMedias(aprovacao, exame);
        } catch (DadoInvalidoException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
        this.diasAntecedenciaAviso = dias;
        this.mediaMinimaAprovacao = aprovacao;
        this.mediaMinimaExame = exame;
        this.idSemestreAtivo = idAtivo == null || idAtivo.isBlank() ? null : idAtivo;
    }
}
