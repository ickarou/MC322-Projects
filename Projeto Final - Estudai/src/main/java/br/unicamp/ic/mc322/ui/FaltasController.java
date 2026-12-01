package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.RegistroFalta;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.model.StatusFaltas;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Aba "Faltas": registrar e remover faltas (F32, F33), limite de faltas (F34) e situação (F35),
 * por disciplina do semestre ativo.
 */
public final class FaltasController extends ControladorDeAba {
    private final HBox conteudo = new HBox(16);
    private final Label rotuloSemestre = new Label();
    private final TableView<Disciplina> tabelaDisciplinas = Tabelas.nova(
            "Nenhuma disciplina no semestre ativo. Cadastre na aba \"Semestres e disciplinas\".");
    private final Label tituloDisciplina = titulo("Disciplina selecionada");
    private final Label resumo = new Label();
    private final ProgressBar barra = new ProgressBar(0);
    private final Label situacao = new Label();
    private final TableView<RegistroFalta> tabelaFaltas = Tabelas.nova("Nenhuma falta registrada.");
    private final Button registrar = new Button("Registrar falta");
    private final Button remover = new Button("Remover falta");

    public FaltasController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        conteudo.getChildren().addAll(montarDisciplinas(), montarDetalhes());
    }

    @Override
    public String getTitulo() {
        return "Faltas";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== montagem da tela

    private VBox montarDisciplinas() {
        Tabelas.colunas(tabelaDisciplinas, List.of(
                Tabelas.coluna("Código", Disciplina::getCodigo),
                Tabelas.coluna("Nome", Disciplina::getNome),
                Tabelas.coluna("Faltas", d -> String.valueOf(d.calcularTotalFaltasUsadas())),
                Tabelas.coluna("Limite", d -> String.valueOf(d.calcularLimiteFaltas())),
                Tabelas.coluna("Restantes", d -> String.valueOf(d.calcularFaltasRestantes())),
                Tabelas.coluna("Situação", d -> d.isTrancada() ? "Trancada" : d.obterStatusFaltas().getNome())));
        tabelaDisciplinas.getSelectionModel().selectedItemProperty().addListener((obs, antiga, nova) -> mostrarDetalhes());
        Label explicacao = new Label("Faltas contadas em horas-aula. O limite é 25% da carga horária: "
                + "créditos × 15 × 0,25 (4 créditos → 15 horas-aula).");
        explicacao.setWrapText(true);
        VBox coluna = new VBox(8, titulo("Disciplinas"), rotuloSemestre, tabelaDisciplinas, explicacao);
        VBox.setVgrow(tabelaDisciplinas, Priority.ALWAYS);
        HBox.setHgrow(coluna, Priority.ALWAYS);
        return coluna;
    }

    private VBox montarDetalhes() {
        resumo.setWrapText(true);
        situacao.setWrapText(true);
        barra.setMaxWidth(Double.MAX_VALUE);
        Tabelas.colunas(tabelaFaltas, List.of(
                Tabelas.coluna("Data", f -> Campos.formatar(f.getData())),
                Tabelas.coluna("Dia", f -> nomeDoDia(f.getData())),
                Tabelas.coluna("Horas-aula", f -> String.valueOf(f.getNumeroAulas()))));
        registrar.setOnAction(e -> registrarFalta());
        remover.setOnAction(e -> removerFalta());
        VBox coluna = new VBox(8, tituloDisciplina, resumo, barra, situacao,
                titulo("Faltas registradas"), tabelaFaltas, new HBox(6, registrar, remover));
        VBox.setVgrow(tabelaFaltas, Priority.ALWAYS);
        coluna.setPrefWidth(380);
        return coluna;
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        Semestre ativo = sistema.getSemestreAtivo();
        rotuloSemestre.setText(ativo == null ? "Nenhum semestre ativo." : "Semestre " + ativo.getRotulo());
        Tabelas.recarregar(tabelaDisciplinas, ativo == null ? List.of() : ativo.getDisciplinas());
        mostrarDetalhes();
    }

    private void mostrarDetalhes() {
        Disciplina d = tabelaDisciplinas.getSelectionModel().getSelectedItem();
        registrar.setDisable(d == null);
        remover.setDisable(d == null);
        if (d == null) {
            tituloDisciplina.setText("Disciplina selecionada");
            resumo.setText("Selecione uma disciplina na lista para ver e registrar as faltas.");
            barra.setProgress(0);
            situacao.setText("");
            Tabelas.recarregar(tabelaFaltas, List.of());
            return;
        }
        int usadas = d.calcularTotalFaltasUsadas();
        int limite = d.calcularLimiteFaltas();
        tituloDisciplina.setText(d.getCodigo() + " – " + d.getNome());
        resumo.setText("Limite (F34): " + d.getCreditos() + " créditos × 15 × 0,25 = " + limite + " horas-aula\n"
                + "Usadas: " + usadas + " de " + limite + " (" + porcentagem(usadas, limite) + ")"
                + "   •   Restantes: " + d.calcularFaltasRestantes());

        StatusFaltas status = d.obterStatusFaltas();
        barra.setProgress(limite == 0 ? 1 : Math.min(1.0, (double) usadas / limite));
        barra.setStyle("-fx-accent: " + corDoStatus(status) + ";");
        situacao.setStyle("-fx-font-weight: bold; -fx-text-fill: " + corDoStatus(status) + ";");
        situacao.setText("Situação: " + status.getNome() + ". " + explicacao(status)
                + (d.isTrancada() ? "\nA disciplina está trancada: as faltas ficam guardadas, mas não geram avisos." : ""));

        List<RegistroFalta> faltas = new ArrayList<>(d.getFaltas());
        faltas.sort(Comparator.comparing(RegistroFalta::getData));
        Tabelas.recarregar(tabelaFaltas, faltas);
    }

    private static String porcentagem(int usadas, int limite) {
        return limite == 0 ? "—" : Math.round(100.0 * usadas / limite) + "% do limite";
    }

    /** F35: ok (menos de 75% do limite), atenção (75% ou mais) ou reprovado por falta (acima do limite). */
    private static String explicacao(StatusFaltas status) {
        switch (status) {
            case OK:
                return "Menos de 75% do limite usado.";
            case ATENCAO:
                return "Você já usou 75% ou mais do limite. Cuidado com as próximas faltas.";
            default:
                return "O limite de faltas foi ultrapassado.";
        }
    }

    private static String corDoStatus(StatusFaltas status) {
        switch (status) {
            case OK:
                return "#2e7d32";      // verde
            case ATENCAO:
                return "#e65100";      // laranja
            default:
                return "#b00020";      // vermelho
        }
    }

    private static String nomeDoDia(LocalDate data) {
        DiaSemana dia = DiaSemana.de(data.getDayOfWeek());
        return dia == null ? "Domingo" : dia.getNome();
    }

    // =================================================================== ações

    /**
     * F32: data dentro do semestre, num dia em que a disciplina tem aula, e número de aulas (horas-aula)
     * de 1 a 12. Quem confere é a Disciplina; o calendário só ajuda, deixando apagados os dias sem aula.
     */
    private void registrarFalta() {
        Disciplina d = tabelaDisciplinas.getSelectionModel().getSelectedItem();
        if (d == null) {
            Avisos.informar("Nada selecionado", "Selecione uma disciplina na lista.");
            return;
        }
        if (d.getHorarios().isEmpty()) {
            Avisos.informar("Sem horários de aula", "Só dá para registrar falta em dia de aula. Cadastre os horários de "
                    + d.getCodigo() + " na aba \"Semestres e disciplinas\".");
            return;
        }
        Semestre s = sistema.getSemestreAtivo();
        LocalDate sugestao = dataSugerida(d, s);
        DatePicker data = Campos.data(sugestao);
        data.setDayCellFactory(calendario -> new DiaDoCalendario(d, s));
        TextField aulas = Campos.numero(String.valueOf(horasDaAula(d, sugestao)));
        data.setOnAction(e -> {
            if (data.getValue() != null && d.temAulaNoDia(DiaSemana.de(data.getValue().getDayOfWeek()))) {
                aulas.setText(String.valueOf(horasDaAula(d, data.getValue())));
            }
        });
        Formulario f = new Formulario("Registrar falta em " + d.getCodigo())
                .campo("Data", data)
                .campo("Horas-aula perdidas", aulas)
                .dica("Dias de aula de " + d.getCodigo() + ": " + d.descreverDiasDeAula()
                        + ". No calendário, os outros dias ficam apagados.")
                .dica("Uma aula das 10:00 às 12:00 conta 2 horas-aula.");
        abrirFormulario(f, () -> d.registrarFalta(Campos.data(data, "Data", true), Campos.inteiro(aulas, "Horas-aula perdidas")));
    }

    /**
     * Célula de um dia no calendário do DatePicker. O JavaFX chama updateItem para cada dia que desenha;
     * aqui o método é sobrescrito (polimorfismo) para desabilitar os dias sem aula da disciplina e os
     * dias fora do semestre.
     */
    private static final class DiaDoCalendario extends DateCell {
        private final Disciplina disciplina;
        private final Semestre semestre;

        DiaDoCalendario(Disciplina disciplina, Semestre semestre) {
            this.disciplina = disciplina;
            this.semestre = semestre;
        }

        @Override
        public void updateItem(LocalDate dia, boolean vazio) {
            super.updateItem(dia, vazio);
            boolean permitido = dia != null
                    && disciplina.temAulaNoDia(DiaSemana.de(dia.getDayOfWeek()))
                    && (semestre == null || semestre.contem(dia));
            setDisable(vazio || !permitido);
        }
    }

    /** F33 */
    private void removerFalta() {
        Disciplina d = tabelaDisciplinas.getSelectionModel().getSelectedItem();
        RegistroFalta falta = selecionado(tabelaFaltas, "uma falta");
        if (d == null || falta == null) {
            return;
        }
        if (confirmar("Remover a falta de " + Campos.formatar(falta.getData()) + "?",
                falta.getNumeroAulas() + " hora(s)-aula deixarão de contar em " + d.getCodigo() + ".")) {
            executar(() -> d.removerFalta(falta));
        }
    }

    /**
     * O dia de aula mais recente até hoje, dentro do semestre (hoje, se hoje tem aula). Se o semestre
     * ainda não começou, o primeiro dia de aula dele.
     */
    private static LocalDate dataSugerida(Disciplina d, Semestre s) {
        LocalDate dia = LocalDate.now();
        if (s != null && dia.isAfter(s.getDataFim())) {
            dia = s.getDataFim();
        }
        LocalDate primeiroDia = s == null ? dia.minusDays(7) : s.getDataInicio();
        for (LocalDate t = dia; !t.isBefore(primeiroDia); t = t.minusDays(1)) {
            if (d.temAulaNoDia(DiaSemana.de(t.getDayOfWeek()))) {
                return t;
            }
        }
        for (LocalDate t = primeiroDia; t.isBefore(primeiroDia.plusDays(7)); t = t.plusDays(1)) {
            if (d.temAulaNoDia(DiaSemana.de(t.getDayOfWeek()))) {
                return t;
            }
        }
        return dia;
    }

    /** Duração (em horas) das aulas da disciplina nesse dia da semana; 2 se não houver aula nesse dia. */
    private static long horasDaAula(Disciplina d, LocalDate data) {
        DiaSemana dia = DiaSemana.de(data.getDayOfWeek());
        long horas = 0;
        for (HorarioAula h : d.getHorarios()) {
            if (h.getDiaSemana() == dia) {
                horas += Duration.between(h.getHoraInicio(), h.getHoraFim()).toHours();
            }
        }
        return horas > 0 ? Math.min(horas, 12) : 2;
    }
}
