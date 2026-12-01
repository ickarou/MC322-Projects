package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.model.Semestre;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Monta a janela principal: as abas no centro e uma barra de informações embaixo.
 * Também tem o relógio que atualiza tudo a cada minuto (F43: as notificações são geradas de novo
 * enquanto o programa está aberto, e o painel mostra a próxima aula do momento).
 */
public final class MainController {
    private final EstudaiSistema sistema;
    private final List<ControladorDeAba> abas = new ArrayList<>();
    private final BorderPane raiz = new BorderPane();
    private final TabPane painelDeAbas = new TabPane();
    private final Label rodape = new Label();
    private final Timeline relogio;
    private Tab abaNotificacoes;

    public MainController(EstudaiSistema sistema) {
        this.sistema = sistema;
        PainelController painel = new PainelController(sistema);
        abas.add(painel);
        abas.add(new SemestresController(sistema));
        abas.add(new AtividadesController(sistema));
        abas.add(new NotasController(sistema));
        abas.add(new FaltasController(sistema));
        abas.add(new GradeController(sistema));
        abas.add(new NotificacoesController(sistema));
        abas.add(new BibliotecaController(sistema));

        painelDeAbas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        for (ControladorDeAba aba : abas) {
            aba.setAoAlterarDados(this::atualizarTudo);
            Tab tab = new Tab(aba.getTitulo(), aba.getConteudo());
            painelDeAbas.getTabs().add(tab);
            if (aba instanceof NotificacoesController) {
                abaNotificacoes = tab;
            }
        }
        painel.setAoAbrirNotificacoes(() -> painelDeAbas.getSelectionModel().select(abaNotificacoes));
        rodape.setPadding(new Insets(4, 10, 4, 10));
        raiz.setCenter(painelDeAbas);
        raiz.setBottom(rodape);

        relogio = new Timeline(new KeyFrame(Duration.minutes(1), evento -> atualizarTudo()));
        relogio.setCycleCount(Animation.INDEFINITE);
        atualizarTudo();
    }

    public Parent getRaiz() {
        return raiz;
    }

    /** Atualiza todas as abas, o número de notificações no título da aba (F23) e a barra de baixo. */
    public void atualizarTudo() {
        for (ControladorDeAba aba : abas) {
            try {
                aba.atualizar();
            } catch (RuntimeException e) {
                // Um problema ao mostrar uma aba não pode derrubar o programa nem impedir as outras de atualizar.
                System.err.println("Erro ao atualizar a aba " + aba.getTitulo() + ": " + e);
            }
        }
        int naoLidas = sistema.contarNotificacoesNaoLidas();
        abaNotificacoes.setText(naoLidas == 0 ? "Notificações" : "Notificações (" + naoLidas + ")");
        Semestre ativo = sistema.getSemestreAtivo();
        rodape.setText("Semestre ativo: " + (ativo == null ? "nenhum" : ativo.getRotulo())
                + "     •     Dados salvos em " + sistema.getPersistencia().getDiretorioBase());
    }

    public void iniciarRelogio() {
        relogio.play();
    }

    public void pararRelogio() {
        relogio.stop();
    }
}
