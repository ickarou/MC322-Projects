package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.model.Configuracao;
import br.unicamp.ic.mc322.notificacoes.Notificacao;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Aba "Notificações": lista os avisos gerados a partir dos dados (F43), por urgência ou por data (F44),
 * marca como lido ou limpa todos (F45) e define a antecedência dos avisos de prazo (F41).
 * Os avisos não ficam guardados: são gerados de novo a cada atualização (e a cada minuto), então
 * refletem na hora qualquer mudança nas atividades, faltas, notas e horários. Só ficam guardados
 * os que o usuário dispensou, para não voltarem a aparecer.
 */
public final class NotificacoesController extends ControladorDeAba {
    private final VBox conteudo = new VBox(10);
    private final ComboBox<Opcao<Boolean>> ordem = new ComboBox<>();
    private final TableView<Notificacao> tabela = Tabelas.nova("Nenhuma notificação no momento.");
    private final Label detalhes = new Label();
    private final Label antecedencia = new Label();

    public NotificacoesController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));

        List<Opcao<Boolean>> opcoes = List.of(
                new Opcao<>("Urgência (mais urgente primeiro)", true),
                new Opcao<>("Data (mais antiga primeiro)", false));
        ordem.getItems().setAll(opcoes);
        ordem.setValue(opcoes.get(0));
        ordem.setOnAction(e -> atualizar());

        Tabelas.colunas(tabela, List.of(
                Tabelas.coluna("Urgência", n -> nomeDaUrgencia(n.getNivelUrgencia())),
                Tabelas.coluna("Tipo", Notificacao::getTipoNotificacao),
                Tabelas.coluna("Data", n -> Campos.formatar(n.getDataReferencia())),
                Tabelas.coluna("Mensagem", Notificacao::gerarMensagem)));
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antiga, nova) -> mostrarDetalhes());
        detalhes.setWrapText(true);

        Button marcarLida = new Button("Marcar como lida");
        marcarLida.setOnAction(e -> marcarComoLida());
        Button limparTodas = new Button("Limpar todas");
        limparTodas.setOnAction(e -> limparTodas());
        Button alterarAntecedencia = new Button("Alterar");
        alterarAntecedencia.setOnAction(e -> alterarAntecedencia());

        Label explicacao = new Label("Os avisos são gerados a partir dos seus dados: prazos próximos, atrasos, "
                + "risco por faltas, próxima aula do dia e sugestão de trancamento. Os marcados como lidos "
                + "não voltam a aparecer, nem depois de fechar o programa.");
        explicacao.setWrapText(true);

        conteudo.getChildren().addAll(
                new HBox(8, new Label("Ordenar por:"), ordem),
                tabela,
                detalhes,
                new HBox(6, marcarLida, limparTodas),
                explicacao,
                titulo("Antecedência dos avisos de prazo"),
                new HBox(8, antecedencia, alterarAntecedencia));
        VBox.setVgrow(tabela, Priority.ALWAYS);
    }

    @Override
    public String getTitulo() {
        return "Notificações";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        boolean porUrgencia = ordem.getValue() == null || ordem.getValue().valor();
        Tabelas.recarregar(tabela, sistema.listarNotificacoes(porUrgencia));
        int dias = sistema.getConfiguracao().getDiasAntecedenciaAviso();
        antecedencia.setText("Avisar quando faltarem até " + dias + (dias == 1 ? " dia" : " dias") + " para o prazo.");
        mostrarDetalhes();
    }

    private void mostrarDetalhes() {
        Notificacao n = tabela.getSelectionModel().getSelectedItem();
        detalhes.setText(n == null ? "Selecione uma notificação para ver a mensagem completa."
                : n.getTipoNotificacao() + ": " + n.gerarMensagem());
    }

    /** F44: os cinco níveis da Atividade 2, do mais urgente (5) ao menos urgente (1). */
    private static String nomeDaUrgencia(int nivel) {
        switch (nivel) {
            case 5:
                return "Máxima";
            case 4:
                return "Alta";
            case 3:
                return "Média";
            case 2:
                return "Baixa";
            default:
                return "Mínima";
        }
    }

    // =================================================================== ações

    /** F45 */
    private void marcarComoLida() {
        Notificacao n = selecionado(tabela, "uma notificação");
        if (n != null) {
            executar(() -> sistema.dispensarNotificacao(n));
        }
    }

    /** F45 */
    private void limparTodas() {
        if (tabela.getItems().isEmpty()) {
            Avisos.informar("Nada para limpar", "Não há notificações no momento.");
            return;
        }
        if (confirmar("Marcar todas as " + tabela.getItems().size() + " notificações como lidas?",
                "Elas não voltam a aparecer. Avisos novos (de outros prazos, faltas ou aulas) continuam chegando.")) {
            executar(sistema::limparTodasNotificacoes);
        }
    }

    /** F41: número inteiro maior que 0 (até 60); começa em 3. */
    private void alterarAntecedencia() {
        Configuracao cfg = sistema.getConfiguracao();
        TextField dias = Campos.numero(String.valueOf(cfg.getDiasAntecedenciaAviso()));
        abrirFormulario(new Formulario("Antecedência dos avisos")
                        .campo("Dias de antecedência", dias)
                        .dica("De 1 a 60. Com 3, uma prova do dia 10 começa a ser avisada no dia 7."),
                () -> cfg.setDiasAntecedenciaAviso(Campos.inteiro(dias, "Dias de antecedência")));
    }
}
