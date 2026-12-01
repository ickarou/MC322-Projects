package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Semestre;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Aba "Semestres e disciplinas": semestres (F1 a F5), disciplinas do semestre ativo (F6 a F9),
 * resumo da disciplina selecionada (F13) e os horários de aula dela (F10 a F12).
 */
public final class SemestresController extends ControladorDeAba {
    private final HBox conteudo = new HBox(16);

    private final Label rotuloAtivo = new Label();
    private final TableView<Semestre> tabelaSemestres = Tabelas.nova("Nenhum semestre cadastrado.");

    private final Label tituloDisciplinas = new Label();
    private final TableView<Disciplina> tabelaDisciplinas = Tabelas.nova("Nenhuma disciplina neste semestre.");

    private final Label resumo = new Label();
    private final ListView<HorarioAula> listaHorarios = new ListView<>();

    public SemestresController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        conteudo.getChildren().addAll(montarSemestres(), montarDisciplinas(), montarDetalhes());
    }

    @Override
    public String getTitulo() {
        return "Semestres e disciplinas";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== montagem da tela

    private VBox montarSemestres() {
        Tabelas.colunas(tabelaSemestres, List.of(
                Tabelas.coluna("Semestre", s -> (s == sistema.getSemestreAtivo() ? "★ " : "") + s.getRotulo()),
                Tabelas.coluna("Início", s -> Campos.formatar(s.getDataInicio())),
                Tabelas.coluna("Fim", s -> Campos.formatar(s.getDataFim()))));
        tabelaSemestres.setPrefWidth(360);
        rotuloAtivo.setStyle("-fx-font-weight: bold; -fx-text-fill: #1b6e2d;");
        rotuloAtivo.setWrapText(true);

        Button novo = new Button("Novo");
        novo.setOnAction(e -> novoSemestre());
        Button editar = new Button("Editar");
        editar.setOnAction(e -> editarSemestre());
        Button remover = new Button("Remover");
        remover.setOnAction(e -> removerSemestre());
        Button ativar = new Button("Tornar ativo");
        ativar.setOnAction(e -> tornarAtivo());

        VBox coluna = new VBox(8, titulo("Semestres"), rotuloAtivo, tabelaSemestres,
                new HBox(6, novo, editar, remover, ativar));
        VBox.setVgrow(tabelaSemestres, Priority.ALWAYS);
        return coluna;
    }

    private VBox montarDisciplinas() {
        Tabelas.colunas(tabelaDisciplinas, List.of(
                Tabelas.coluna("Código", Disciplina::getCodigo),
                Tabelas.coluna("Nome", Disciplina::getNome),
                Tabelas.coluna("Créditos", d -> String.valueOf(d.getCreditos())),
                Tabelas.coluna("Situação", d -> sistema.obterSituacao(d).getNome())));
        tabelaDisciplinas.getSelectionModel().selectedItemProperty().addListener((obs, antiga, nova) -> mostrarDetalhes());

        Button nova = new Button("Nova");
        nova.setOnAction(e -> novaDisciplina());
        Button editar = new Button("Editar");
        editar.setOnAction(e -> editarDisciplina());
        Button remover = new Button("Remover");
        remover.setOnAction(e -> removerDisciplina());
        Button trancar = new Button("Trancar / destrancar");
        trancar.setOnAction(e -> trancarOuDestrancar());

        VBox coluna = new VBox(8, tituloDisciplinas, tabelaDisciplinas, new HBox(6, nova, editar, remover, trancar));
        VBox.setVgrow(tabelaDisciplinas, Priority.ALWAYS);
        HBox.setHgrow(coluna, Priority.ALWAYS);
        return coluna;
    }

    private VBox montarDetalhes() {
        resumo.setWrapText(true);
        listaHorarios.setPlaceholder(new Label("Nenhum horário cadastrado."));
        listaHorarios.setPrefHeight(160);

        Button adicionar = new Button("Adicionar");
        adicionar.setOnAction(e -> adicionarHorario());
        Button editar = new Button("Editar");
        editar.setOnAction(e -> editarHorario());
        Button remover = new Button("Remover");
        remover.setOnAction(e -> removerHorario());

        VBox coluna = new VBox(8, titulo("Disciplina selecionada"), resumo,
                titulo("Horários de aula"), listaHorarios, new HBox(6, adicionar, editar, remover));
        coluna.setPrefWidth(320);
        return coluna;
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        Tabelas.recarregar(tabelaSemestres, sistema.getSemestres());
        Semestre ativo = sistema.getSemestreAtivo();
        rotuloAtivo.setText(ativo == null ? "Nenhum semestre ativo." : "★ Semestre ativo: " + ativo.getRotulo()
                + "\nAs outras abas mostram os dados dele.");
        tituloDisciplinas.setText(ativo == null ? "Disciplinas" : "Disciplinas de " + ativo.getRotulo());
        tituloDisciplinas.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Tabelas.recarregar(tabelaDisciplinas, ativo == null ? List.of() : ativo.getDisciplinas());
        mostrarDetalhes();
    }

    /** F13: resumo da disciplina selecionada (situação, média, faltas e próximas atividades). */
    private void mostrarDetalhes() {
        Disciplina d = tabelaDisciplinas.getSelectionModel().getSelectedItem();
        if (d == null) {
            resumo.setText("Selecione uma disciplina para ver o resumo e os horários.");
            listaHorarios.getItems().clear();
            return;
        }
        StringBuilder texto = new StringBuilder();
        texto.append(d.getCodigo()).append(" – ").append(d.getNome());
        if (d.isTrancada()) {
            texto.append("  [trancada]");
        }
        texto.append("\nProfessor(a): ").append(d.getProfessor().isEmpty() ? "—" : d.getProfessor())
                .append("  •  ").append(d.getCreditos()).append(" créditos");
        texto.append("\nSituação: ").append(sistema.obterSituacao(d).getNome());
        texto.append("\nMédia atual: ").append(mediaAtual(d));
        texto.append("\nFaltas: ").append(d.calcularTotalFaltasUsadas()).append(" de ").append(d.calcularLimiteFaltas())
                .append(" (").append(d.obterStatusFaltas().getNome()).append(")");
        texto.append("\nPróximas atividades:");
        List<Atividade> proximas = d.getAtividades().stream()
                .filter(a -> !a.estaEncerrada())
                .sorted(Comparator.comparing(Atividade::getPrazo))
                .limit(3)
                .toList();
        if (proximas.isEmpty()) {
            texto.append(" nenhuma");
        }
        for (Atividade a : proximas) {
            texto.append("\n  • ").append(a.getTitulo()).append(" (").append(a.getTipoAtividade().getNome())
                    .append(") – ").append(Campos.formatarDiaMes(a.getPrazo()));
        }
        resumo.setText(texto.toString());
        listaHorarios.getItems().setAll(d.getHorarios());
    }

    private static String mediaAtual(Disciplina d) {
        try {
            return Campos.formatar(d.calcularMediaAtual());
        } catch (FormulaInvalidaException e) {
            return "não foi possível calcular (" + e.getMessage() + ")";
        }
    }

    // =================================================================== semestres (F1 a F4)

    private void novoSemestre() {
        LocalDate hoje = LocalDate.now();
        TextField ano = Campos.numero(String.valueOf(hoje.getYear()));
        TextField numero = Campos.numero(String.valueOf(sistema.getSemestres().size() + 1));
        DatePicker inicio = Campos.data(hoje);
        DatePicker fim = Campos.data(hoje.plusMonths(4));
        DatePicker limite = Campos.data(null);
        Formulario f = formularioSemestre("Novo semestre", ano, numero, inicio, fim, limite);
        abrirFormulario(f, () -> {
            Semestre s = sistema.cadastrarSemestre(Campos.inteiro(ano, "Ano"), Campos.inteiro(numero, "Semestre no curso"),
                    Campos.data(inicio, "Início", true), Campos.data(fim, "Fim", true),
                    Campos.data(limite, "Limite de trancamento", false));
            sistema.alternarSemestreAtivo(s);
        });
    }

    private void editarSemestre() {
        Semestre s = selecionado(tabelaSemestres, "um semestre");
        if (s == null) {
            return;
        }
        TextField ano = Campos.numero(String.valueOf(s.getAno()));
        TextField numero = Campos.numero(String.valueOf(s.getNumeroSemestre()));
        DatePicker inicio = Campos.data(s.getDataInicio());
        DatePicker fim = Campos.data(s.getDataFim());
        DatePicker limite = Campos.data(s.getDataLimiteTrancamento());
        Formulario f = formularioSemestre("Editar " + s.getRotulo(), ano, numero, inicio, fim, limite);
        abrirFormulario(f, () -> sistema.editarSemestre(s, Campos.inteiro(ano, "Ano"),
                Campos.inteiro(numero, "Semestre no curso"), Campos.data(inicio, "Início", true),
                Campos.data(fim, "Fim", true), Campos.data(limite, "Limite de trancamento", false)));
    }

    private static Formulario formularioSemestre(String titulo, TextField ano, TextField numero,
                                                 DatePicker inicio, DatePicker fim, DatePicker limite) {
        return new Formulario(titulo)
                .campo("Ano", ano)
                .campo("Semestre no curso", numero)
                .dica("Ex.: 4 para o 4º semestre do curso.")
                .campo("Início", inicio)
                .campo("Fim", fim)
                .campo("Limite de trancamento", limite)
                .dica("Opcional. Precisa ficar entre o início e o fim do semestre.");
    }

    private void removerSemestre() {
        Semestre s = selecionado(tabelaSemestres, "um semestre");
        if (s != null && confirmar("Remover o semestre " + s.getRotulo() + "?",
                "Serão apagados também as disciplinas, atividades, horários, faltas, notas e PDFs dele. "
                        + "Isso não pode ser desfeito.")) {
            executar(() -> sistema.removerSemestre(s));
        }
    }

    private void tornarAtivo() {
        Semestre s = selecionado(tabelaSemestres, "um semestre");
        if (s != null) {
            executar(() -> sistema.alternarSemestreAtivo(s));
        }
    }

    // =================================================================== disciplinas (F6 a F9)

    private void novaDisciplina() {
        Semestre ativo = sistema.getSemestreAtivo();
        if (ativo == null) {
            Avisos.informar("Nenhum semestre ativo", "Cadastre ou ative um semestre antes.");
            return;
        }
        TextField codigo = Campos.texto("");
        TextField nome = Campos.texto("");
        TextField professor = Campos.texto("");
        TextField creditos = Campos.numero("4");
        Formulario f = formularioDisciplina("Nova disciplina em " + ativo.getRotulo(), codigo, nome, professor, creditos);
        abrirFormulario(f, () -> sistema.cadastrarDisciplina(ativo, codigo.getText(), nome.getText(),
                professor.getText(), Campos.inteiro(creditos, "Créditos")));
    }

    private void editarDisciplina() {
        Disciplina d = selecionado(tabelaDisciplinas, "uma disciplina");
        if (d == null) {
            return;
        }
        TextField codigo = Campos.texto(d.getCodigo());
        TextField nome = Campos.texto(d.getNome());
        TextField professor = Campos.texto(d.getProfessor());
        TextField creditos = Campos.numero(String.valueOf(d.getCreditos()));
        Formulario f = formularioDisciplina("Editar " + d.getCodigo(), codigo, nome, professor, creditos);
        abrirFormulario(f, () -> sistema.editarDisciplina(d, codigo.getText(), nome.getText(), professor.getText(),
                Campos.inteiro(creditos, "Créditos")));
    }

    private static Formulario formularioDisciplina(String titulo, TextField codigo, TextField nome,
                                                   TextField professor, TextField creditos) {
        return new Formulario(titulo)
                .campo("Código", codigo)
                .campo("Nome", nome)
                .campo("Professor(a)", professor)
                .campo("Créditos", creditos)
                .dica("O limite de faltas é calculado a partir dos créditos (25% da carga horária).");
    }

    private void removerDisciplina() {
        Disciplina d = selecionado(tabelaDisciplinas, "uma disciplina");
        if (d != null && confirmar("Remover a disciplina " + d.getCodigo() + "?",
                "Serão apagados também as atividades, horários, faltas, notas e PDFs dela. Isso não pode ser desfeito.\n\n"
                        + "Se você só deixou de cursar a disciplina, use \"Trancar\", que guarda os dados.")) {
            executar(() -> sistema.removerDisciplina(d.getSemestre(), d));
        }
    }

    private void trancarOuDestrancar() {
        Disciplina d = selecionado(tabelaDisciplinas, "uma disciplina");
        if (d == null) {
            return;
        }
        if (d.isTrancada()) {
            executar(() -> sistema.destrancarDisciplina(d));
        } else if (confirmar("Trancar a disciplina " + d.getCodigo() + "?",
                "Os dados continuam guardados para consulta, mas ela sai da grade, do painel inicial, "
                        + "da lista de atividades e das notificações.")) {
            executar(() -> sistema.trancarDisciplina(d));
        }
    }

    // =================================================================== horários (F10 a F12)

    private void adicionarHorario() {
        Disciplina d = selecionado(tabelaDisciplinas, "uma disciplina");
        if (d == null) {
            return;
        }
        ComboBox<DiaSemana> dia = new ComboBox<>();
        dia.getItems().setAll(DiaSemana.values());
        dia.setValue(DiaSemana.SEGUNDA);
        TextField inicio = Campos.numero("8:00");
        TextField fim = Campos.numero("10:00");
        TextField sala = Campos.texto("");
        abrirFormulario(formularioHorario("Novo horário de " + d.getCodigo(), dia, inicio, fim, sala),
                () -> d.adicionarHorario(new HorarioAula(dia.getValue(), Campos.hora(inicio, "Início"),
                        Campos.hora(fim, "Fim"), sala.getText())));
    }

    private void editarHorario() {
        Disciplina d = selecionado(tabelaDisciplinas, "uma disciplina");
        HorarioAula h = listaHorarios.getSelectionModel().getSelectedItem();
        if (d == null) {
            return;
        }
        if (h == null) {
            Avisos.informar("Nada selecionado", "Selecione um horário na lista.");
            return;
        }
        ComboBox<DiaSemana> dia = new ComboBox<>();
        dia.getItems().setAll(DiaSemana.values());
        dia.setValue(h.getDiaSemana());
        TextField inicio = Campos.numero(Campos.formatar(h.getHoraInicio()));
        TextField fim = Campos.numero(Campos.formatar(h.getHoraFim()));
        TextField sala = Campos.texto(h.getSala());
        abrirFormulario(formularioHorario("Editar horário de " + d.getCodigo(), dia, inicio, fim, sala),
                () -> d.editarHorario(h, dia.getValue(), Campos.hora(inicio, "Início"), Campos.hora(fim, "Fim"),
                        sala.getText()));
    }

    private static Formulario formularioHorario(String titulo, ComboBox<DiaSemana> dia, TextField inicio,
                                                TextField fim, TextField sala) {
        return new Formulario(titulo)
                .campo("Dia", dia)
                .campo("Início", inicio)
                .campo("Fim", fim)
                .dica("Horas no formato 10:00.")
                .campo("Sala", sala);
    }

    private void removerHorario() {
        Disciplina d = tabelaDisciplinas.getSelectionModel().getSelectedItem();
        HorarioAula h = listaHorarios.getSelectionModel().getSelectedItem();
        if (d == null || h == null) {
            Avisos.informar("Nada selecionado", "Selecione um horário na lista.");
            return;
        }
        executar(() -> d.removerHorario(h));
    }
}
