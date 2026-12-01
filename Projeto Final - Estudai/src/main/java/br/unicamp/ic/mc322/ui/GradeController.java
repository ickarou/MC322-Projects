package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.model.DiaSemana;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.HorarioAula;
import br.unicamp.ic.mc322.model.Semestre;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Aba "Grade": a grade semanal do semestre ativo em tabela, dia × horário, com a sala (F36),
 * destacando as aulas de hoje e a próxima aula (F37). Disciplinas trancadas não aparecem.
 *
 * As linhas da tabela são os intervalos entre os horários de início e fim das aulas (por exemplo,
 * 08:00–10:00, 10:00–12:00, 14:00–16:00). Assim, a tabela fica compacta e funciona também com aulas
 * que começam em horários "quebrados", como 9:30. Uma aula de várias linhas ocupa todas elas.
 * A aba é refeita a cada minuto (pelo MainController), então os destaques acompanham o relógio.
 */
public final class GradeController extends ControladorDeAba {
    private static final String CELULA = "-fx-border-color: #c8c8c8; -fx-border-width: 0 1 1 0; -fx-padding: 4 6 4 6;";
    private static final String COR_CABECALHO = "#eeeeee";
    private static final String COR_CABECALHO_HOJE = "#90caf9";
    private static final String COR_AULA = "#e3ecf7";
    private static final String COR_COLUNA_HOJE = "#f2f8ff";
    private static final String COR_AULA_HOJE = "#bbdefb";
    private static final String COR_AGORA = "#c8e6c9";
    private static final String COR_PROXIMA = "#ffe0b2";

    private final HBox conteudo = new HBox(16);
    private final Label tituloGrade = titulo("Grade semanal");
    private final Label aviso = new Label();
    private final GridPane grade = new GridPane();
    private final Label hoje = new Label();
    private final Label proxima = new Label();

    public GradeController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        aviso.setWrapText(true);
        hoje.setWrapText(true);
        proxima.setWrapText(true);

        ScrollPane rolagem = new ScrollPane(grade);
        rolagem.setFitToWidth(true);
        VBox colunaGrade = new VBox(8, tituloGrade, aviso, rolagem);
        VBox.setVgrow(rolagem, Priority.ALWAYS);
        HBox.setHgrow(colunaGrade, Priority.ALWAYS);

        VBox painel = new VBox(8, titulo("Hoje"), hoje, titulo("Próxima aula"), proxima,
                titulo("Legenda"), legenda(COR_AULA_HOJE, "Aula de hoje"), legenda(COR_AGORA, "Acontecendo agora"),
                legenda(COR_PROXIMA, "Próxima aula"), legenda(COR_AULA, "Outras aulas"));
        painel.setPrefWidth(280);
        painel.setMinWidth(240);
        conteudo.getChildren().addAll(colunaGrade, painel);
    }

    @Override
    public String getTitulo() {
        return "Grade";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        LocalDate data = LocalDate.now();
        LocalTime agora = LocalTime.now();
        DiaSemana diaHoje = DiaSemana.de(data.getDayOfWeek());   // null no domingo
        Semestre s = sistema.getSemestreAtivo();
        List<HorarioAula> aulas = s == null ? List.of() : s.obterGradeSemanal();
        HorarioAula proximaAula = s == null ? null : s.obterProximaAula(diaHoje, agora);

        tituloGrade.setText(s == null ? "Grade semanal" : "Grade semanal – " + s.getRotulo());
        if (s != null && !aulas.isEmpty() && !s.contem(data)) {
            aviso.setText("Atenção: hoje (" + Campos.formatar(data) + ") está fora das datas do semestre ativo ("
                    + Campos.formatar(s.getDataInicio()) + " a " + Campos.formatar(s.getDataFim()) + ").");
        } else {
            aviso.setText("");
        }
        montarGrade(aulas, diaHoje, agora, proximaAula);
        hoje.setText(textoDeHoje(aulas, data, diaHoje, agora));
        proxima.setText(textoDaProxima(proximaAula, data, diaHoje, agora));
    }

    // =================================================================== a tabela (F36 e F37)

    private void montarGrade(List<HorarioAula> aulas, DiaSemana diaHoje, LocalTime agora, HorarioAula proximaAula) {
        grade.getChildren().clear();
        grade.getColumnConstraints().clear();
        if (aulas.isEmpty()) {
            Label vazio = new Label(sistema.getSemestreAtivo() == null
                    ? "Nenhum semestre ativo. Crie um na aba \"Semestres e disciplinas\"."
                    : "Nenhuma aula na grade. Cadastre os horários das disciplinas na aba \"Semestres e disciplinas\" "
                    + "(disciplinas trancadas não aparecem).");
            vazio.setWrapText(true);
            grade.add(vazio, 0, 0);
            return;
        }

        // Colunas: segunda a sexta sempre; sábado só se houver aula no sábado.
        List<DiaSemana> dias = new ArrayList<>(List.of(DiaSemana.SEGUNDA, DiaSemana.TERCA, DiaSemana.QUARTA,
                DiaSemana.QUINTA, DiaSemana.SEXTA));
        // Linhas: os intervalos entre todos os horários de início e fim, em ordem (o TreeSet ordena e tira repetidos).
        TreeSet<LocalTime> marcos = new TreeSet<>();
        for (HorarioAula h : aulas) {
            if (h.getDiaSemana() == DiaSemana.SABADO && !dias.contains(DiaSemana.SABADO)) {
                dias.add(DiaSemana.SABADO);
            }
            marcos.add(h.getHoraInicio());
            marcos.add(h.getHoraFim());
        }
        List<LocalTime> horarios = new ArrayList<>(marcos);
        int linhas = horarios.size() - 1;

        ColumnConstraints colunaHorario = new ColumnConstraints();
        colunaHorario.setMinWidth(100);
        grade.getColumnConstraints().add(colunaHorario);
        for (int c = 0; c < dias.size(); c++) {
            ColumnConstraints colunaDia = new ColumnConstraints();
            colunaDia.setMinWidth(110);
            colunaDia.setHgrow(Priority.ALWAYS);
            grade.getColumnConstraints().add(colunaDia);
        }

        // Cabeçalhos
        grade.add(celula("Horário", COR_CABECALHO, true, Pos.CENTER), 0, 0);
        for (int c = 0; c < dias.size(); c++) {
            DiaSemana dia = dias.get(c);
            boolean ehHoje = dia == diaHoje;
            grade.add(celula(dia.getNome() + (ehHoje ? " (hoje)" : ""),
                    ehHoje ? COR_CABECALHO_HOJE : COR_CABECALHO, true, Pos.CENTER), c + 1, 0);
        }
        for (int r = 0; r < linhas; r++) {
            grade.add(celula(Campos.formatar(horarios.get(r)) + " – " + Campos.formatar(horarios.get(r + 1)),
                    COR_CABECALHO, false, Pos.CENTER), 0, r + 1);
        }

        // Aulas: cada uma ocupa da linha do seu início até a linha do seu fim.
        boolean[][] ocupada = new boolean[dias.size()][linhas];
        for (HorarioAula h : aulas) {
            int coluna = dias.indexOf(h.getDiaSemana());
            int primeira = horarios.indexOf(h.getHoraInicio());
            int ultima = horarios.indexOf(h.getHoraFim());   // exclusiva
            for (int r = primeira; r < ultima; r++) {
                ocupada[coluna][r] = true;
            }
            boolean ehHoje = h.getDiaSemana() == diaHoje;
            boolean acontecendo = ehHoje && !agora.isBefore(h.getHoraInicio()) && agora.isBefore(h.getHoraFim());
            boolean ehProxima = h == proximaAula;
            String cor = acontecendo ? COR_AGORA : ehProxima ? COR_PROXIMA : ehHoje ? COR_AULA_HOJE : COR_AULA;
            String texto = descricaoNaGrade(h) + (acontecendo ? "\n● Agora" : ehProxima ? "\n▶ Próxima aula" : "");
            grade.add(celula(texto, cor, ehHoje || ehProxima, Pos.TOP_LEFT), coluna + 1, primeira + 1, 1, ultima - primeira);
        }

        // Células vazias (para desenhar as linhas da tabela), com a coluna de hoje levemente colorida.
        for (int c = 0; c < dias.size(); c++) {
            for (int r = 0; r < linhas; r++) {
                if (!ocupada[c][r]) {
                    grade.add(celula("", dias.get(c) == diaHoje ? COR_COLUNA_HOJE : "white", false, Pos.CENTER), c + 1, r + 1);
                }
            }
        }
    }

    private static Label celula(String texto, String cor, boolean negrito, Pos alinhamento) {
        Label l = new Label(texto);
        l.setWrapText(true);
        l.setAlignment(alinhamento);
        l.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        l.setMinHeight(44);
        l.setStyle(CELULA + "-fx-background-color: " + cor + ";" + (negrito ? "-fx-font-weight: bold;" : ""));
        return l;
    }

    private static String descricaoNaGrade(HorarioAula h) {
        Disciplina d = h.getDisciplina();
        String sala = h.getSala().isEmpty() ? "" : "\nSala " + h.getSala();
        return (d == null ? "?" : d.getCodigo()) + sala;
    }

    private static Label legenda(String cor, String texto) {
        Label quadrado = new Label("      ");
        quadrado.setStyle("-fx-background-color: " + cor + "; -fx-border-color: #999999;");
        Label l = new Label(texto, quadrado);
        l.setGraphicTextGap(8);
        return l;
    }

    // =================================================================== painel lateral (usado também pela aba Início)

    /** As aulas de hoje, uma por linha, com "(agora)" ou "(já terminou)". */
    static String textoDeHoje(List<HorarioAula> aulas, LocalDate data, DiaSemana diaHoje, LocalTime agora) {
        String cabecalho = (diaHoje == null ? "Domingo" : diaHoje.getNome()) + ", " + Campos.formatar(data) + "\n";
        StringBuilder t = new StringBuilder();
        for (HorarioAula h : aulas) {
            if (h.getDiaSemana() != diaHoje) {
                continue;
            }
            String quando = agora.isBefore(h.getHoraInicio()) ? ""
                    : agora.isBefore(h.getHoraFim()) ? "  (agora)" : "  (já terminou)";
            t.append(Campos.formatar(h.getHoraInicio())).append("–").append(Campos.formatar(h.getHoraFim()))
                    .append("  ").append(nomeCompleto(h)).append(quando).append("\n");
        }
        return cabecalho + (t.length() == 0 ? "Nenhuma aula hoje." : t.toString().stripTrailing());
    }

    /** A próxima aula e quando ela é ("Hoje", "Amanhã" ou o dia da semana com a data). */
    static String textoDaProxima(HorarioAula h, LocalDate data, DiaSemana diaHoje, LocalTime agora) {
        if (h == null) {
            return "Nenhuma aula cadastrada.";
        }
        // Quantos dias faltam (0 = hoje). Se a aula de hoje já começou, a próxima vez é daqui a 7 dias.
        int dias = (h.getDiaSemana().getDiaJava().getValue() - data.getDayOfWeek().getValue() + 7) % 7;
        if (dias == 0 && (h.getDiaSemana() != diaHoje || !h.getHoraInicio().isAfter(agora))) {
            dias = 7;
        }
        String quando = dias == 0 ? "Hoje" : dias == 1 ? "Amanhã"
                : h.getDiaSemana().getNome() + ", " + Campos.formatarDiaMes(data.plusDays(dias));
        return nomeCompleto(h) + "\n" + quando + ", " + Campos.formatar(h.getHoraInicio()) + "–"
                + Campos.formatar(h.getHoraFim()) + (h.getSala().isEmpty() ? "" : ", sala " + h.getSala());
    }

    private static String nomeCompleto(HorarioAula h) {
        Disciplina d = h.getDisciplina();
        return d == null ? "?" : d.getCodigo() + " – " + d.getNome();
    }
}
