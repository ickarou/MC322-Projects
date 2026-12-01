package br.unicamp.ic.mc322.ui;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;
import java.util.function.Function;

/** Atalhos para montar as tabelas (TableView) das abas. */
public final class Tabelas {

    private Tabelas() {
    }

    /** Tabela vazia, com as colunas ocupando a largura toda e um texto para quando não houver linhas. */
    public static <T> TableView<T> nova(String textoQuandoVazia) {
        TableView<T> tabela = new TableView<>();
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabela.setPlaceholder(new Label(textoQuandoVazia));
        return tabela;
    }

    /**
     * Coluna de texto. O valor de cada célula vem da função: por exemplo,
     * coluna("Código", Disciplina::getCodigo) mostra o código de cada disciplina.
     */
    public static <T> TableColumn<T, String> coluna(String titulo, Function<T, String> valor) {
        TableColumn<T, String> coluna = new TableColumn<>(titulo);
        coluna.setCellValueFactory(celula -> new ReadOnlyStringWrapper(valor.apply(celula.getValue())));
        return coluna;
    }

    public static <T> void colunas(TableView<T> tabela, List<TableColumn<T, String>> colunas) {
        tabela.getColumns().addAll(colunas);
    }

    /**
     * Troca as linhas da tabela, mantendo selecionada a mesma linha de antes, se ela ainda existir.
     * O refresh() obriga a tabela a recalcular o texto das células: sem ele, quando as linhas são os
     * mesmos objetos de antes, o JavaFX reaproveita as células e mostra valores desatualizados
     * (por exemplo, o "(ativo)" continuava no semestre antigo).
     */
    public static <T> void recarregar(TableView<T> tabela, List<T> itens) {
        T selecionado = tabela.getSelectionModel().getSelectedItem();
        tabela.getItems().setAll(itens);
        tabela.refresh();
        if (selecionado != null && itens.contains(selecionado)) {
            tabela.getSelectionModel().select(selecionado);
        }
    }
}
