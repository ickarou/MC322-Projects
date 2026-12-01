package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.AtividadeAvaliativa;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.exceptions.EstudaiException;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.medias.MediaAritmetica;
import br.unicamp.ic.mc322.medias.MediaGeometrica;
import br.unicamp.ic.mc322.medias.MediaPersonalizada;
import br.unicamp.ic.mc322.medias.MediaPonderada;
import br.unicamp.ic.mc322.medias.RegraMedia;
import br.unicamp.ic.mc322.model.Bonus;
import br.unicamp.ic.mc322.model.Configuracao;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.model.SituacaoDisciplina;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Aba "Notas": por disciplina, lançar e remover notas (F24, F25), bônus (F26), regra de média (F27),
 * média atual (F28), nota do exame (F29), nota necessária (F30) e situação (F31).
 */
public final class NotasController extends ControladorDeAba {
    private static final String ARITMETICA = "aritmetica";
    private static final String PONDERADA = "ponderada";
    private static final String GEOMETRICA = "geometrica";
    private static final String PERSONALIZADA = "personalizada";

    private final VBox conteudo = new VBox(10);
    private final ComboBox<Disciplina> disciplina = new ComboBox<>();
    private final TableView<AtividadeAvaliativa> tabela = Tabelas.nova(
            "Nenhuma prova ou trabalho nesta disciplina. Cadastre na aba Atividades.");
    private final Label resultado = new Label();
    private final Label regra = new Label();
    private final ListView<Bonus> listaBonus = new ListView<>();
    private final Label exame = new Label();
    private final Button botaoExame = new Button("Lançar nota do exame");
    private final Button botaoRemoverExame = new Button("Remover");
    private final Label medias = new Label();

    public NotasController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        disciplina.setOnAction(e -> mostrarDisciplina());
        HBox topo = new HBox(8, new Label("Disciplina:"), disciplina);
        HBox centro = new HBox(16, montarAvaliacoes(), montarPainel());
        VBox.setVgrow(centro, Priority.ALWAYS);
        conteudo.getChildren().addAll(topo, centro);
    }

    @Override
    public String getTitulo() {
        return "Notas";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== montagem da tela

    private VBox montarAvaliacoes() {
        Tabelas.colunas(tabela, List.of(
                Tabelas.coluna("Sigla", AtividadeAvaliativa::getSigla),
                Tabelas.coluna("Título", Atividade::getTitulo),
                Tabelas.coluna("Peso", a -> a instanceof Prova p && p.isSubstitutiva() ? "—" : Campos.formatar(a.getPeso())),
                Tabelas.coluna("Nota", a -> a.possuiNotaLancada() ? Campos.formatar(a.getNota()) : "—"),
                Tabelas.coluna("Na média", NotasController::comoEntraNaMedia)));
        Button lancar = new Button("Lançar / editar nota");
        lancar.setOnAction(e -> lancarNota());
        Button remover = new Button("Remover nota");
        remover.setOnAction(e -> removerNota());
        VBox coluna = new VBox(8, titulo("Avaliações"), tabela, new HBox(6, lancar, remover));
        VBox.setVgrow(tabela, Priority.ALWAYS);
        HBox.setHgrow(coluna, Priority.ALWAYS);
        return coluna;
    }

    private VBox montarPainel() {
        resultado.setWrapText(true);
        regra.setWrapText(true);
        medias.setWrapText(true);
        exame.setWrapText(true);
        listaBonus.setPrefHeight(90);
        listaBonus.setPlaceholder(new Label("Nenhum bônus."));

        Button trocarRegra = new Button("Trocar regra de média");
        trocarRegra.setOnAction(e -> trocarRegra());
        Button adicionarBonus = new Button("Adicionar bônus");
        adicionarBonus.setOnAction(e -> adicionarBonus());
        Button removerBonus = new Button("Remover bônus");
        removerBonus.setOnAction(e -> removerBonus());
        botaoExame.setOnAction(e -> lancarExame());
        botaoRemoverExame.setOnAction(e -> executarNaDisciplina(Disciplina::removerNotaExame));
        Button alterarMedias = new Button("Alterar");
        alterarMedias.setOnAction(e -> alterarMediasMinimas());

        VBox painel = new VBox(8,
                titulo("Resultado"), resultado,
                titulo("Regra de média"), regra, trocarRegra,
                titulo("Bônus"), listaBonus, new HBox(6, adicionarBonus, removerBonus),
                titulo("Exame"), exame, new HBox(6, botaoExame, botaoRemoverExame),
                titulo("Médias mínimas"), medias, alterarMedias);
        painel.setPrefWidth(360);
        return painel;
    }

    /** Explica como a avaliação entra no cálculo (substitutiva, sem nota etc.). */
    private static String comoEntraNaMedia(AtividadeAvaliativa a) {
        if (a instanceof Prova p && p.isSubstitutiva()) {
            return "no lugar de " + p.getProvaSubstituida().getSigla();
        }
        Prova sub = a.getDisciplina().buscarSubstitutivaDe(a);
        if (sub != null && sub.possuiNotaLancada()) {
            return "usa a nota da " + sub.getSigla() + " (" + Campos.formatar(sub.getNota()) + ")";
        }
        return a.possuiNotaLancada() ? Campos.formatar(a.getNota()) : "vale 0 por enquanto";
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        Disciplina anterior = disciplina.getValue();
        Semestre ativo = sistema.getSemestreAtivo();
        List<Disciplina> lista = ativo == null ? List.of() : ativo.getDisciplinas();
        disciplina.getItems().setAll(lista);
        if (anterior != null && lista.contains(anterior)) {
            disciplina.setValue(anterior);
        } else if (!lista.isEmpty()) {
            disciplina.setValue(lista.get(0));
        }
        mostrarDisciplina();
    }

    private void mostrarDisciplina() {
        Configuracao cfg = sistema.getConfiguracao();
        boolean padraoUnicamp = cfg.getMediaMinimaAprovacao() == Configuracao.MEDIA_APROVACAO_PADRAO
                && cfg.getMediaMinimaExame() == Configuracao.MEDIA_EXAME_PADRAO;
        medias.setText("Aprovação com média " + Campos.formatar(cfg.getMediaMinimaAprovacao())
                + "; exame com média acima de " + Campos.formatar(cfg.getMediaMinimaExame())
                + ". Valem para todas as disciplinas."
                + (padraoUnicamp ? "" : "\nAtenção: diferente do padrão da Unicamp (aprovação com 5,00 e exame acima de 2,50)."));
        medias.setStyle(padraoUnicamp ? "" : "-fx-text-fill: #b00020;");
        Disciplina d = disciplina.getValue();
        if (d == null) {
            Tabelas.recarregar(tabela, List.of());
            listaBonus.getItems().clear();
            resultado.setText("Cadastre uma disciplina na aba \"Semestres e disciplinas\".");
            regra.setText("—");
            exame.setText("—");
            botaoExame.setDisable(true);
            botaoRemoverExame.setDisable(true);
            return;
        }
        List<AtividadeAvaliativa> avaliacoes = new ArrayList<>();
        for (Atividade a : d.getAtividades()) {
            if (a instanceof AtividadeAvaliativa av) {
                avaliacoes.add(av);
            }
        }
        Tabelas.recarregar(tabela, avaliacoes);
        listaBonus.getItems().setAll(d.getBonus());
        regra.setText(d.getRegraMedia().getDescricaoRegra()
                + (d.getRegraMedia() instanceof MediaPersonalizada mp && mp.getFormulaExame() != null
                ? "\nExame: " + mp.getFormulaExame() : ""));

        SituacaoDisciplina situacao = sistema.obterSituacao(d);
        boolean temExame = d.getNotaExame() != null;
        String regraExame = d.getRegraMedia() instanceof MediaPersonalizada mp && mp.getFormulaExame() != null
                ? "Regra do exame: " + mp.getFormulaExame()
                : "Regra do exame: (média + exame) ÷ 2; quem passa fica com a média de aprovação ("
                        + Campos.formatar(sistema.getConfiguracao().getMediaMinimaAprovacao()) + ", definida em \"Médias mínimas\").";
        exame.setText((temExame ? "Nota do exame: " + Campos.formatar(d.getNotaExame())
                : situacao == SituacaoDisciplina.EM_EXAME ? "Você está de exame. Lance a nota quando sair."
                : "Disponível quando a situação for \"Em exame\".") + "\n" + regraExame);
        botaoExame.setDisable(!temExame && situacao != SituacaoDisciplina.EM_EXAME);   // F29
        botaoRemoverExame.setDisable(!temExame);
        resultado.setText(textoResultado(d, situacao));
    }

    private String textoResultado(Disciplina d, SituacaoDisciplina situacao) {
        StringBuilder t = new StringBuilder();
        try {
            t.append("Média atual: ").append(Campos.formatar(d.calcularMediaAtual()));
            if (d.getNotaExame() != null) {
                t.append("\nMédia final (com exame): ").append(Campos.formatar(sistema.calcularMediaFinal(d)));
            }
        } catch (FormulaInvalidaException e) {
            t.append("A média não pôde ser calculada: ").append(e.getMessage());
        }
        t.append("\nSituação: ").append(situacao.getNome());
        t.append("\n").append(textoNotaNecessaria(d));
        return t.toString();
    }

    /** F30: quanto precisa tirar nas avaliações que faltam. */
    private String textoNotaNecessaria(Disciplina d) {
        double minima = sistema.getConfiguracao().getMediaMinimaAprovacao();
        if (d.obterAvaliacoesParaMedia().isEmpty()) {
            return "Cadastre provas ou trabalhos na aba Atividades.";
        }
        if (!d.possuiAvaliacoesPendentes()) {
            return "Todas as avaliações já têm nota.";
        }
        try {
            double necessaria = d.calcularNotaNecessaria(minima);
            if (necessaria == 0) {
                return "Você já tem média para aprovação, mesmo tirando 0 no que falta.";
            }
            if (necessaria > 10) {
                return "Não é mais possível chegar a " + Campos.formatar(minima) + " só com as avaliações que faltam.";
            }
            return "Para chegar a " + Campos.formatar(minima) + ", precisa tirar " + Campos.formatar(necessaria)
                    + " em cada avaliação ainda sem nota.";
        } catch (FormulaInvalidaException e) {
            return "A nota necessária não pôde ser calculada: " + e.getMessage();
        }
    }

    // =================================================================== ações

    /** Devolve a disciplina escolhida, ou avisa e devolve null. */
    private Disciplina disciplinaEscolhida() {
        Disciplina d = disciplina.getValue();
        if (d == null) {
            Avisos.informar("Nenhuma disciplina", "Escolha uma disciplina no topo da aba.");
        }
        return d;
    }

    private interface AcaoNaDisciplina {
        void executar(Disciplina d) throws EstudaiException;
    }

    private void executarNaDisciplina(AcaoNaDisciplina acao) {
        Disciplina d = disciplinaEscolhida();
        if (d != null) {
            executar(() -> acao.executar(d));
        }
    }

    /** F24 e F25 */
    private void lancarNota() {
        AtividadeAvaliativa a = selecionado(tabela, "uma prova ou um trabalho");
        if (a == null) {
            return;
        }
        TextField nota = Campos.numero(a.possuiNotaLancada() ? Campos.formatar(a.getNota()) : "");
        abrirFormulario(new Formulario("Nota de " + a.getSigla() + " – " + a.getTitulo())
                        .campo("Nota (0 a 10)", nota)
                        .dica("Pode usar vírgula, ex.: 7,5."),
                () -> a.lancarNota(Campos.decimal(nota, "Nota")));
    }

    private void removerNota() {
        AtividadeAvaliativa a = selecionado(tabela, "uma prova ou um trabalho");
        if (a != null) {
            executar(a::removerNota);
        }
    }

    /** F26 */
    private void adicionarBonus() {
        Disciplina d = disciplinaEscolhida();
        if (d == null) {
            return;
        }
        TextField valor = Campos.numero("0,5");
        ComboBox<Opcao<AtividadeAvaliativa>> alvo = new ComboBox<>();
        List<Opcao<AtividadeAvaliativa>> opcoes = new ArrayList<>();
        opcoes.add(new Opcao<>("Nota final da disciplina", null));
        for (Atividade a : d.getAtividades()) {
            if (a instanceof AtividadeAvaliativa av && !(a instanceof Prova p && p.isSubstitutiva())) {
                opcoes.add(new Opcao<>(av.getSigla() + " – " + av.getTitulo(), av));
            }
        }
        alvo.getItems().setAll(opcoes);
        alvo.setValue(opcoes.get(0));
        abrirFormulario(new Formulario("Novo bônus em " + d.getCodigo())
                        .campo("Valor", valor)
                        .campo("Onde aplicar", alvo)
                        .dica("Notas e médias nunca passam de 10."),
                () -> d.adicionarBonus(Campos.decimal(valor, "Valor"), alvo.getValue() == null ? null : alvo.getValue().valor()));
    }

    private void removerBonus() {
        Disciplina d = disciplinaEscolhida();
        Bonus b = listaBonus.getSelectionModel().getSelectedItem();
        if (d != null && b == null) {
            Avisos.informar("Nada selecionado", "Selecione um bônus na lista.");
        } else if (d != null) {
            executar(() -> d.removerBonus(b));
        }
    }

    /** F29 */
    private void lancarExame() {
        Disciplina d = disciplinaEscolhida();
        if (d == null) {
            return;
        }
        TextField nota = Campos.numero(d.getNotaExame() == null ? "" : Campos.formatar(d.getNotaExame()));
        abrirFormulario(new Formulario("Nota do exame de " + d.getCodigo()).campo("Nota (0 a 10)", nota),
                () -> d.lancarNotaExame(Campos.decimal(nota, "Nota")));
    }

    private void alterarMediasMinimas() {
        Configuracao cfg = sistema.getConfiguracao();
        TextField aprovacao = Campos.numero(Campos.formatar(cfg.getMediaMinimaAprovacao()));
        TextField exameMinimo = Campos.numero(Campos.formatar(cfg.getMediaMinimaExame()));
        abrirFormulario(new Formulario("Médias mínimas")
                        .campo("Aprovação a partir de", aprovacao)
                        .campo("Exame com média acima de", exameMinimo)
                        .dica("Na Unicamp: aprovação com 5,0 e exame acima de 2,5."),
                () -> cfg.setMediasMinimas(Campos.decimal(aprovacao, "Aprovação"), Campos.decimal(exameMinimo, "Exame")));
    }

    // =================================================================== regra de média (F27)

    private void trocarRegra() {
        Disciplina d = disciplinaEscolhida();
        if (d == null) {
            return;
        }
        RegraMedia atual = d.getRegraMedia();
        ComboBox<Opcao<String>> tipo = new ComboBox<>();
        List<Opcao<String>> tipos = List.of(
                new Opcao<>("Média aritmética (soma das notas ÷ quantidade)", ARITMETICA),
                new Opcao<>("Média ponderada (usa os pesos)", PONDERADA),
                new Opcao<>("Média geométrica (raiz do produto das notas)", GEOMETRICA),
                new Opcao<>("Fórmula personalizada", PERSONALIZADA));
        tipo.getItems().setAll(tipos);
        tipo.setValue(tipos.get(atual instanceof MediaPonderada ? 1 : atual instanceof MediaGeometrica ? 2
                : atual instanceof MediaPersonalizada ? 3 : 0));

        TextField formula = Campos.texto(atual instanceof MediaPersonalizada mp ? mp.getFormula() : "");
        TextField formulaExame = Campos.texto(atual instanceof MediaPersonalizada mp && mp.getFormulaExame() != null
                ? mp.getFormulaExame() : "");
        Label validacao = new Label();
        validacao.setWrapText(true);
        validacao.setMaxWidth(440);

        List<String> siglas = new ArrayList<>(d.getSiglasAvaliacoes());
        VBox tecladoMedia = calculadora(formula, siglas, true);
        VBox tecladoExame = calculadora(formulaExame, List.of("MEDIA", "EXAME"), false);

        Runnable conferir = () -> {
            boolean personalizada = PERSONALIZADA.equals(tipo.getValue().valor());
            formula.setDisable(!personalizada);
            formulaExame.setDisable(!personalizada);
            tecladoMedia.setDisable(!personalizada);
            tecladoExame.setDisable(!personalizada);
            if (!personalizada) {
                validacao.setText("");
                return;
            }
            try {
                new MediaPersonalizada(formula.getText(), formulaExame.getText(), d.getSiglasAvaliacoes());
                validacao.setStyle("-fx-text-fill: #1b6e2d;");
                validacao.setText("Fórmula válida.");
            } catch (FormulaInvalidaException ex) {
                validacao.setStyle("-fx-text-fill: #b00020;");
                validacao.setText(ex.getMessage());
            }
        };
        tipo.setOnAction(e -> conferir.run());
        formula.textProperty().addListener((obs, antes, depois) -> conferir.run());
        formulaExame.textProperty().addListener((obs, antes, depois) -> conferir.run());
        conferir.run();

        String aprovacao = Campos.formatar(sistema.getConfiguracao().getMediaMinimaAprovacao());
        Formulario f = new Formulario("Regra de média de " + d.getCodigo())
                .campo("Regra", tipo)
                .campo("Fórmula da média", formula)
                .campo("", tecladoMedia)
                .dica("Ex.: (P1 + 2*P2 + max(T1, T2)) / 4. Passe o mouse sobre os botões para ver o que fazem.")
                .campo("Fórmula do exame", formulaExame)
                .campo("", tecladoExame)
                .dica("Opcional. Sem fórmula, vale a regra da Unicamp: (média + exame) ÷ 2, e quem passa no exame "
                        + "fica com " + aprovacao + ". Para escrever essa regra: min(" + aprovacao.replace(',', '.')
                        + ", (MEDIA + EXAME) / 2).")
                .campo("", validacao);
        abrirFormulario(f, () -> {
            String escolhido = tipo.getValue().valor();
            if (ARITMETICA.equals(escolhido)) {
                d.setRegraMedia(new MediaAritmetica());
            } else if (PONDERADA.equals(escolhido)) {
                d.setRegraMedia(new MediaPonderada());
            } else if (GEOMETRICA.equals(escolhido)) {
                d.setRegraMedia(new MediaGeometrica());
            } else {
                d.setRegraMedia(new MediaPersonalizada(formula.getText(), formulaExame.getText(), d.getSiglasAvaliacoes()));
            }
        });
    }

    /**
     * "Calculadora" de uma fórmula: botões que só escrevem no campo de texto. Quem confere se a fórmula
     * está certa continua sendo a MediaPersonalizada (a cada mudança no texto).
     * Linhas: variáveis (siglas, ou MEDIA e EXAME), operações, números e, por fim, funções e apagar.
     */
    private static VBox calculadora(TextField formula, List<String> variaveis, boolean comFuncaoMedia) {
        HBox linhaVariaveis = new HBox(4);
        for (String v : variaveis) {
            linhaVariaveis.getChildren().add(botaoDeFormula(v, v, formula, dicaDaVariavel(v)));
        }
        if (variaveis.isEmpty()) {
            linhaVariaveis.getChildren().add(new Label("Cadastre provas ou trabalhos para usar as siglas."));
        }
        HBox operacoes = new HBox(4,
                botaoDeFormula("+", " + ", formula, null), botaoDeFormula("−", " - ", formula, null),
                botaoDeFormula("×", " * ", formula, null), botaoDeFormula("÷", " / ", formula, null),
                botaoDeFormula("x²", "^2", formula, "Eleva ao quadrado. Ex.: P1^2 é P1 × P1."),
                botaoDeFormula("^", "^", formula, "Potência. Ex.: P1^3 é P1 ao cubo; P1^0.5 é a raiz quadrada de P1."),
                botaoDeFormula("(", "(", formula, null), botaoDeFormula(")", ")", formula, null),
                botaoDeFormula(",", ", ", formula, "Separa os valores dentro de max(, min( e média(."));
        HBox numeros = new HBox(4);
        for (int i = 0; i <= 9; i++) {
            numeros.getChildren().add(botaoDeFormula(String.valueOf(i), String.valueOf(i), formula, null));
        }
        numeros.getChildren().add(botaoDeFormula(".", ".", formula, "Casa decimal. Ex.: 0.4"));

        HBox funcoes = new HBox(4,
                botaoDeFormula("max(", "max(", formula,
                        "O maior dos valores. Ex.: max(T1, T2) conta só o melhor dos dois trabalhos."),
                botaoDeFormula("min(", "min(", formula,
                        "O menor dos valores. Ex.: min(5, (MEDIA + EXAME) / 2) não deixa a média final passar de 5."));
        if (comFuncaoMedia) {
            funcoes.getChildren().add(botaoDeFormula("média(", "media(", formula,
                    "Média simples dos valores. Ex.: media(L1, L2, L3) é a média das três listas."));
        }
        Button apagar = new Button("Apagar último");
        apagar.setOnAction(e -> formula.setText(apagarUltimo(formula.getText())));
        Button limpar = new Button("Limpar");
        limpar.setOnAction(e -> formula.setText(""));
        funcoes.getChildren().addAll(apagar, limpar);
        return new VBox(4, linhaVariaveis, operacoes, numeros, funcoes);
    }

    private static String dicaDaVariavel(String variavel) {
        if (variavel.equals("MEDIA")) {
            return "A média do semestre, antes do exame.";
        }
        if (variavel.equals("EXAME")) {
            return "A nota do exame.";
        }
        return "A nota da avaliação " + variavel + ".";
    }

    private static Button botaoDeFormula(String rotulo, String texto, TextField formula, String dica) {
        Button botao = new Button(rotulo);
        botao.setOnAction(e -> formula.setText(formula.getText() + texto));
        if (dica != null) {
            botao.setTooltip(new Tooltip(dica));
        }
        return botao;
    }

    /**
     * Apaga o último pedaço da fórmula, ignorando os espaços do fim: uma função inteira com o parêntese
     * ("max("), uma sigla inteira ("P1", "MEDIA") ou, nos outros casos, um caractere (um dígito, um operador).
     */
    private static String apagarUltimo(String formula) {
        String s = formula.stripTrailing();
        if (s.isEmpty()) {
            return "";
        }
        int inicio = s.length() - 1;
        if (s.charAt(inicio) == '(') {
            while (inicio > 0 && Character.isLetter(s.charAt(inicio - 1))) {
                inicio--;
            }
        } else if (Character.isLetterOrDigit(s.charAt(inicio))) {
            int i = inicio;
            while (i > 0 && Character.isLetterOrDigit(s.charAt(i - 1))) {
                i--;
            }
            boolean temLetra = false;
            for (int k = i; k < s.length(); k++) {
                if (Character.isLetter(s.charAt(k))) {
                    temLetra = true;
                }
            }
            if (temLetra) {
                inicio = i;   // sigla inteira; num número, apaga um dígito por vez
            }
        }
        return s.substring(0, inicio).stripTrailing();
    }
}
