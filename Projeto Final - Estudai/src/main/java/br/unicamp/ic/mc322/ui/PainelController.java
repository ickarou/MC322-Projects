package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.notificacoes.Notificacao;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Aba "Início" (F23): resumo do semestre ativo, com as aulas de hoje, a barra de progresso das
 * atividades, o ícone com a quantidade de notificações não lidas, os próximos prazos e a situação
 * de cada disciplina. Disciplinas trancadas não entram no resumo.
 */
public final class PainelController extends ControladorDeAba {
    private static final int PRAZOS_MOSTRADOS = 5;
    private static final int AVISOS_MOSTRADOS = 3;

    private final HBox conteudo = new HBox(20);
    private final Label saudacao = new Label();
    private final Label aulasDeHoje = new Label();
    private final Label proximaAula = new Label();
    private final ProgressBar barra = new ProgressBar(0);
    private final Label progresso = new Label();
    private final Label prazos = new Label();
    private final Label iconeNotificacoes = new Label();
    private final Label textoNotificacoes = new Label();
    private final Label avisos = new Label();
    private final TableView<Disciplina> disciplinas = Tabelas.nova("Nenhuma disciplina em andamento no semestre ativo.");
    private Runnable aoAbrirNotificacoes = () -> { };

    public PainelController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(16));
        saudacao.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        for (Label l : List.of(aulasDeHoje, proximaAula, progresso, prazos, textoNotificacoes, avisos)) {
            l.setWrapText(true);
        }
        barra.setMaxWidth(Double.MAX_VALUE);

        VBox esquerda = new VBox(8, saudacao,
                titulo("Aulas de hoje"), aulasDeHoje,
                titulo("Próxima aula"), proximaAula,
                titulo("Progresso do semestre"), barra, progresso,
                titulo("Próximos prazos"), prazos);
        esquerda.setPrefWidth(420);
        esquerda.setMinWidth(320);

        Button verNotificacoes = new Button("Ver notificações");
        verNotificacoes.setOnAction(e -> aoAbrirNotificacoes.run());
        Tabelas.colunas(disciplinas, List.of(
                Tabelas.coluna("Disciplina", d -> d.getCodigo() + " – " + d.getNome()),
                Tabelas.coluna("Média atual", PainelController::mediaAtual),
                Tabelas.coluna("Faltas", d -> d.calcularTotalFaltasUsadas() + " de " + d.calcularLimiteFaltas()),
                Tabelas.coluna("Situação", d -> sistema.obterSituacao(d).getNome())));

        VBox direita = new VBox(8,
                titulo("Notificações"), new HBox(10, iconeNotificacoes, textoNotificacoes, verNotificacoes), avisos,
                titulo("Disciplinas"), disciplinas);
        VBox.setVgrow(disciplinas, Priority.ALWAYS);
        HBox.setHgrow(direita, Priority.ALWAYS);

        conteudo.getChildren().addAll(esquerda, direita);
    }

    @Override
    public String getTitulo() {
        return "Início";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    /** O MainController informa o que fazer ao clicar em "Ver notificações" (mudar para aquela aba). */
    void setAoAbrirNotificacoes(Runnable acao) {
        this.aoAbrirNotificacoes = acao;
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        LocalDate hoje = LocalDate.now();
        LocalTime agora = LocalTime.now();
        DiaSemana diaHoje = DiaSemana.de(hoje.getDayOfWeek());
        Semestre s = sistema.getSemestreAtivo();
        saudacao.setText("Hoje é " + (diaHoje == null ? "Domingo" : diaHoje.getNome()) + ", " + Campos.formatar(hoje)
                + (s == null ? "" : "   •   " + s.getRotulo()));

        List<HorarioAula> aulas = s == null ? List.of() : s.obterAulasDoDia(diaHoje);   // sem as trancadas
        aulasDeHoje.setText(GradeController.textoDeHoje(aulas, hoje, diaHoje, agora));
        proximaAula.setText(GradeController.textoDaProxima(s == null ? null : s.obterProximaAula(diaHoje, agora),
                hoje, diaHoje, agora));

        mostrarProgresso(s);
        mostrarPrazos(hoje);
        mostrarNotificacoes();

        List<Disciplina> emAndamento = new ArrayList<>();
        if (s != null) {
            for (Disciplina d : s.getDisciplinas()) {
                if (!d.isTrancada()) {
                    emAndamento.add(d);
                }
            }
        }
        Tabelas.recarregar(disciplinas, emAndamento);
    }

    /** F23: fração das atividades encerradas, só das disciplinas não trancadas (Semestre.calcularProgresso). */
    private void mostrarProgresso(Semestre s) {
        int total = 0;
        int encerradas = 0;
        for (Atividade a : sistema.listarAtividadesSemestreAtivo(false)) {
            total++;
            if (a.estaEncerrada()) {
                encerradas++;
            }
        }
        double fracao = s == null ? 0 : s.calcularProgresso();
        barra.setProgress(fracao);
        progresso.setText(total == 0 ? "Nenhuma atividade cadastrada ainda."
                : encerradas + " de " + total + " atividades concluídas (" + Math.round(fracao * 100) + "%)");
    }

    /** As próximas atividades ainda abertas, da mais urgente (atrasadas primeiro) para a mais distante. */
    private void mostrarPrazos(LocalDate hoje) {
        List<Atividade> abertas = new ArrayList<>();
        for (Atividade a : sistema.listarAtividadesSemestreAtivo(false)) {
            if (!a.estaEncerrada()) {
                abertas.add(a);
            }
        }
        abertas.sort(Comparator.comparing(Atividade::getPrazo));
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < abertas.size() && i < PRAZOS_MOSTRADOS; i++) {
            Atividade a = abertas.get(i);
            t.append(Campos.formatarDiaMes(a.getPrazo())).append("   ").append(a.getTitulo())
                    .append(" (").append(a.getDisciplina().getCodigo()).append(")   ")
                    .append(a.getStatus(hoje).getNome()).append("\n");
        }
        if (abertas.size() > PRAZOS_MOSTRADOS) {
            t.append("... e mais ").append(abertas.size() - PRAZOS_MOSTRADOS).append(" na aba Atividades.");
        }
        prazos.setText(t.length() == 0 ? "Nenhuma atividade em aberto." : t.toString().stripTrailing());
    }

    /** F23: o "ícone" é um círculo com o número de notificações não lidas (vermelho se houver alguma). */
    private void mostrarNotificacoes() {
        List<Notificacao> lista = sistema.listarNotificacoes(true);
        int n = lista.size();
        iconeNotificacoes.setText(String.valueOf(n));
        iconeNotificacoes.setStyle("-fx-background-color: " + (n == 0 ? "#9e9e9e" : "#d32f2f")
                + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14px;"
                + " -fx-background-radius: 14; -fx-padding: 3 10 3 10;");
        textoNotificacoes.setText(n == 0 ? "Nenhuma notificação não lida."
                : n == 1 ? "notificação não lida" : "notificações não lidas");
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < n && i < AVISOS_MOSTRADOS; i++) {
            t.append("• ").append(lista.get(i)).append("\n");
        }
        if (n > AVISOS_MOSTRADOS) {
            t.append("... e mais ").append(n - AVISOS_MOSTRADOS).append(".");
        }
        avisos.setText(t.toString().stripTrailing());
    }

    private static String mediaAtual(Disciplina d) {
        try {
            return Campos.formatar(d.calcularMediaAtual());
        } catch (FormulaInvalidaException e) {
            return "fórmula inválida";
        }
    }
}
