package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.model.Configuracao;
import br.unicamp.ic.mc322.persistencia.PersistenciaCSV;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;

/**
 * Ponto de entrada do programa (mainClass do build.gradle). Rode com: .\gradlew run
 *
 * Ao abrir, carrega os dados (F38, F40). Ao fechar, salva (F39). Se algo der errado, mostra um
 * aviso e o programa continua (F42).
 */
public class EstudaiApp extends Application {
    private EstudaiSistema sistema;
    private MainController principal;

    @Override
    public void start(Stage palco) {
        // Rede de segurança: as ações das abas já tratam os erros (ControladorDeAba.executar). Se mesmo assim
        // algum erro inesperado acontecer na interface (por exemplo, ao selecionar uma linha de tabela), ele
        // aparece numa caixa de alerta (F42) e o programa continua, em vez de a exceção escapar para o terminal.
        Thread.currentThread().setUncaughtExceptionHandler((thread, erro) -> avisarErroInesperado(erro));

        Path pastaDeDados = new Configuracao().getDiretorioDados();
        sistema = new EstudaiSistema(new PersistenciaCSV(pastaDeDados));
        String problemaAoAbrir = null;
        try {
            sistema.carregarDados();
        } catch (ArquivoCorrompidoException e) {
            problemaAoAbrir = e.getMessage();
        } catch (RuntimeException e) {
            // Por exemplo, sem permissão para criar a pasta de dados.
            problemaAoAbrir = "Não foi possível abrir a pasta de dados " + pastaDeDados + ". " + Avisos.mensagemDe(e);
        }

        principal = new MainController(sistema);
        palco.setTitle("Estudaí");
        palco.setScene(new Scene(principal.getRaiz(), 1100, 700));
        palco.setMinWidth(800);
        palco.setMinHeight(550);
        palco.setOnCloseRequest(evento -> {
            if (!salvarAoFechar()) {
                evento.consume();   // o usuário preferiu não fechar
            }
        });
        palco.show();
        principal.iniciarRelogio();

        if (problemaAoAbrir != null) {
            if (sistema.isDadosCarregados()) {
                Avisos.erro("Alguns dados não foram carregados", problemaAoAbrir);
            } else {
                Avisos.erro("Os dados não puderam ser abertos", problemaAoAbrir
                        + "\n\nNada será salvo nesta sessão, para não apagar os seus arquivos.");
            }
        }
    }

    private static void avisarErroInesperado(Throwable erro) {
        System.err.println("Erro inesperado na interface: " + erro);
        // runLater: o alerta abre depois que o JavaFX terminar o que estava fazendo quando o erro aconteceu.
        Platform.runLater(() -> {
            try {
                Avisos.erro("Erro inesperado", erro instanceof Exception e ? Avisos.mensagemDe(e)
                        : "Ocorreu um erro inesperado (" + erro.getClass().getSimpleName() + ").");
            } catch (RuntimeException falhaAoAvisar) {
                System.err.println("Não foi possível mostrar o alerta: " + falhaAoAvisar);
            }
        });
    }

    /** Salva ao fechar. Se não conseguir, pergunta se o usuário quer fechar mesmo assim. */
    private boolean salvarAoFechar() {
        if (!sistema.isDadosCarregados()) {
            return true;   // os dados não foram abertos: não há o que salvar
        }
        try {
            sistema.salvarDados();
            return true;
        } catch (ArquivoCorrompidoException | RuntimeException e) {
            return Avisos.confirmar("Não foi possível salvar", Avisos.mensagemDe(e)
                    + "\n\nFechar mesmo assim? As últimas alterações serão perdidas.");
        }
    }

    @Override
    public void stop() {
        if (principal != null) {
            principal.pararRelogio();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
