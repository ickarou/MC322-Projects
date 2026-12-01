package br.unicamp.ic.mc322.atividades;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.persistencia.Csv;
import br.unicamp.ic.mc322.persistencia.PersistivelCSV;

/** Uma etapa de trabalho ou um tópico de prova (F18). */
public class ItemChecklist implements PersistivelCSV {
    private String descricao;
    private boolean concluido;

    public ItemChecklist(String descricao) throws DadoInvalidoException {
        setDescricao(descricao);
    }

    public final void setDescricao(String descricao) throws DadoInvalidoException {
        if (descricao == null || descricao.isBlank()) {
            throw new DadoInvalidoException("Descreva o item do checklist.");
        }
        this.descricao = descricao.trim();
    }

    public void marcar() {
        concluido = true;
    }

    public void desmarcar() {
        concluido = false;
    }

    public boolean isConcluido() {
        return concluido;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public String toCSV() {
        return Csv.juntar(descricao, concluido);
    }

    /** Como o item aparece na tela: [x] para concluído, [ ] para pendente. */
    @Override
    public String toString() {
        return (concluido ? "[x] " : "[  ] ") + descricao;
    }
}
