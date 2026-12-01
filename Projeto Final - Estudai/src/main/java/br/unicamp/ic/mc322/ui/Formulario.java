package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.exceptions.EstudaiException;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

import java.util.Optional;

/**
 * Janela de formulário: uma linha por campo (rótulo à esquerda, controle à direita) e os botões OK e Cancelar.
 *
 * Ao clicar em OK, a ação é executada. Se ela der erro (por exemplo, um prazo fora do semestre), aparece
 * o aviso e a janela continua aberta com tudo o que foi digitado, para o usuário só corrigir o campo errado.
 */
public final class Formulario {
    private final Dialog<ButtonType> dialogo = new Dialog<>();
    private final GridPane grade = new GridPane();
    private int linhas;

    public Formulario(String titulo) {
        dialogo.setTitle("Estudaí");
        dialogo.setHeaderText(titulo);
        grade.setHgap(10);
        grade.setVgap(8);
        grade.setPadding(new Insets(10));
        dialogo.getDialogPane().setContent(grade);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
    }

    /** Acrescenta uma linha com um rótulo e um controle (campo de texto, data, lista...). */
    public Formulario campo(String rotulo, Node controle) {
        grade.add(new Label(rotulo), 0, linhas);
        grade.add(controle, 1, linhas);
        linhas++;
        return this;
    }

    /** Acrescenta uma linha só com um texto de explicação. */
    public Formulario dica(String texto) {
        Label dica = new Label(texto);
        dica.setStyle("-fx-text-fill: #666666;");
        dica.setWrapText(true);
        dica.setMaxWidth(460);   // sem isso, uma dica longa alargaria a janela em vez de quebrar a linha
        grade.add(dica, 1, linhas);
        linhas++;
        return this;
    }

    /**
     * Mostra a janela e espera o usuário. Devolve true se ele confirmou e a ação deu certo,
     * false se ele cancelou.
     */
    boolean mostrar(ControladorDeAba.AcaoDoUsuario aoConfirmar) {
        Node botaoOk = dialogo.getDialogPane().lookupButton(ButtonType.OK);
        botaoOk.addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                aoConfirmar.executar();
            } catch (EstudaiException | RuntimeException e) {
                Avisos.erro("Verifique os dados", Avisos.mensagemDe(e));
                evento.consume();   // não fecha a janela
            }
        });
        Optional<ButtonType> resposta = dialogo.showAndWait();
        return resposta.isPresent() && resposta.get() == ButtonType.OK;
    }
}
