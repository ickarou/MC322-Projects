package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.exceptions.EstudaiException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.Region;

import java.util.Optional;

/**
 * F42: caixas de alerta do JavaFX para mostrar erros e pedir confirmações.
 * O programa continua funcionando depois do aviso.
 */
public final class Avisos {

    private Avisos() {
    }

    public static void erro(String titulo, String mensagem) {
        mostrar(Alert.AlertType.ERROR, titulo, mensagem);
    }

    public static void informar(String titulo, String mensagem) {
        mostrar(Alert.AlertType.INFORMATION, titulo, mensagem);
    }

    /** Pergunta "sim ou não"; devolve true se o usuário confirmar. */
    public static boolean confirmar(String titulo, String mensagem) {
        Alert alerta = criar(Alert.AlertType.CONFIRMATION, titulo, mensagem);
        Optional<ButtonType> resposta = alerta.showAndWait();
        return resposta.isPresent() && resposta.get() == ButtonType.OK;
    }

    /**
     * Texto para mostrar ao usuário a partir de uma exceção. As exceções do Estudaí já têm mensagens
     * escritas para o usuário; as outras (erros inesperados) ganham uma explicação genérica.
     */
    public static String mensagemDe(Exception e) {
        if (e instanceof EstudaiException || e instanceof IllegalArgumentException) {
            if (e.getMessage() != null && !e.getMessage().isBlank()) {
                return e.getMessage();
            }
        }
        return "Ocorreu um erro inesperado (" + e.getClass().getSimpleName()
                + (e.getMessage() == null ? "" : ": " + e.getMessage()) + ").";
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensagem) {
        criar(tipo, titulo, mensagem).showAndWait();
    }

    private static Alert criar(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle("Estudaí");
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensagem);
        // Sem isto, mensagens longas (como a lista de problemas ao abrir os dados) ficam cortadas.
        alerta.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alerta;
    }
}
