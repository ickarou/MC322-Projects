package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.atividades.AtividadeAvaliativa;
import br.unicamp.ic.mc322.atividades.ItemChecklist;
import br.unicamp.ic.mc322.atividades.Leitura;
import br.unicamp.ic.mc322.atividades.Prova;
import br.unicamp.ic.mc322.atividades.Trabalho;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Prioridade;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.model.StatusAtividade;
import br.unicamp.ic.mc322.ordenacao.EstrategiaOrdenacaoAtividade;
import br.unicamp.ic.mc322.ordenacao.OrdenacaoPorDisciplina;
import br.unicamp.ic.mc322.ordenacao.OrdenacaoPorPrazo;
import br.unicamp.ic.mc322.ordenacao.OrdenacaoPorPrioridade;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Aba "Atividades": provas, trabalhos e leituras do semestre ativo.
 * Cadastro (F14), edição (F15), remoção (F16), concluir/reabrir (F17), checklist (F18),
 * progresso (F19), atrasadas (F20), ordenação trocada na hora (F21) e filtros e busca (F22).
 */
public final class AtividadesController extends ControladorDeAba {
    private final VBox conteudo = new VBox(10);

    // filtros e ordenação
    private final ComboBox<Opcao<Disciplina>> filtroDisciplina = new ComboBox<>();
    private final ComboBox<Opcao<Class<? extends Atividade>>> filtroTipo = new ComboBox<>();
    private final ComboBox<Opcao<StatusAtividade>> filtroStatus = new ComboBox<>();
    private final TextField busca = new TextField();
    private final CheckBox mostrarTrancadas = new CheckBox("Mostrar trancadas");
    private final ComboBox<EstrategiaOrdenacaoAtividade> ordenacao = new ComboBox<>();
    private boolean montandoFiltros;

    // lista e detalhes
    private final TableView<Atividade> tabela = Tabelas.nova("Nenhuma atividade. Use os botões abaixo para cadastrar.");
    private final Label detalhes = new Label();
    private final Label tituloChecklist = new Label();
    private final ListView<ItemChecklist> checklist = new ListView<>();
    private final HBox botoesChecklist = new HBox(6);
    private final Button botaoPaginas = new Button("Atualizar páginas lidas");

    public AtividadesController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        HBox centro = new HBox(16, montarLista(), montarDetalhes());
        VBox.setVgrow(centro, Priority.ALWAYS);
        conteudo.getChildren().addAll(montarFiltros(), centro);
    }

    @Override
    public String getTitulo() {
        return "Atividades";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== montagem da tela

    private VBox montarFiltros() {
        List<Opcao<Class<? extends Atividade>>> tipos = new ArrayList<>();
        tipos.add(new Opcao<>("Todos os tipos", null));
        tipos.add(new Opcao<>("Provas", Prova.class));
        tipos.add(new Opcao<>("Trabalhos", Trabalho.class));
        tipos.add(new Opcao<>("Leituras", Leitura.class));
        filtroTipo.getItems().setAll(tipos);
        filtroTipo.setValue(tipos.get(0));

        List<Opcao<StatusAtividade>> status = new ArrayList<>();
        status.add(new Opcao<>("Todos os status", null));
        for (StatusAtividade s : StatusAtividade.values()) {
            status.add(new Opcao<>(s.getNome(), s));
        }
        filtroStatus.getItems().setAll(status);
        filtroStatus.setValue(status.get(0));

        busca.setPromptText("Buscar pelo título");
        busca.setPrefColumnCount(16);

        ordenacao.getItems().setAll(new OrdenacaoPorPrazo(), new OrdenacaoPorPrioridade(), new OrdenacaoPorDisciplina());
        ordenacao.setValue(ordenacao.getItems().get(0));

        filtroDisciplina.setOnAction(e -> recarregarTabela());
        filtroTipo.setOnAction(e -> recarregarTabela());
        filtroStatus.setOnAction(e -> recarregarTabela());
        mostrarTrancadas.setOnAction(e -> {
            recarregarFiltroDisciplina();
            recarregarTabela();
        });
        busca.textProperty().addListener((obs, antes, depois) -> recarregarTabela());
        ordenacao.setOnAction(e -> {
            if (ordenacao.getValue() != null) {
                sistema.setOrdenadorAtividades(ordenacao.getValue());   // F21: Strategy trocada em tempo de execução
                recarregarTabela();
            }
        });

        HBox linha1 = new HBox(8, new Label("Disciplina:"), filtroDisciplina, new Label("Tipo:"), filtroTipo,
                new Label("Status:"), filtroStatus);
        HBox linha2 = new HBox(8, busca, mostrarTrancadas, new Label("Ordenar por:"), ordenacao);
        return new VBox(6, linha1, linha2);
    }

    private VBox montarLista() {
        Tabelas.colunas(tabela, List.of(
                Tabelas.coluna("Título", Atividade::getTitulo),
                Tabelas.coluna("Tipo", AtividadesController::tipo),
                Tabelas.coluna("Disciplina", a -> a.getDisciplina().getCodigo()),
                Tabelas.coluna("Prazo", a -> Campos.formatar(a.getPrazo())),
                Tabelas.coluna("Prioridade", a -> a.getPrioridade().getNome()),
                Tabelas.coluna("Status", a -> a.getStatus().getNome()),
                Tabelas.coluna("Progresso", a -> Math.round(a.calcularProgresso() * 100) + "%")));
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antiga, nova) -> mostrarDetalhes());

        Button prova = new Button("Nova prova");
        prova.setOnAction(e -> novaProva());
        Button trabalho = new Button("Novo trabalho");
        trabalho.setOnAction(e -> novoTrabalho());
        Button leitura = new Button("Nova leitura");
        leitura.setOnAction(e -> novaLeitura());
        Button editar = new Button("Editar");
        editar.setOnAction(e -> editar());
        Button remover = new Button("Remover");
        remover.setOnAction(e -> remover());
        Button concluir = new Button("Concluir / reabrir");
        concluir.setOnAction(e -> concluirOuReabrir());

        VBox coluna = new VBox(8, tabela, new HBox(6, prova, trabalho, leitura, editar, remover, concluir));
        VBox.setVgrow(tabela, Priority.ALWAYS);
        HBox.setHgrow(coluna, Priority.ALWAYS);
        return coluna;
    }

    private VBox montarDetalhes() {
        detalhes.setWrapText(true);
        tituloChecklist.setStyle("-fx-font-weight: bold;");
        checklist.setPrefHeight(180);
        checklist.setPlaceholder(new Label("Nenhum item. Use \"Adicionar\"."));

        Button adicionar = new Button("Adicionar");
        adicionar.setOnAction(e -> adicionarItem());
        Button marcar = new Button("Marcar / desmarcar");
        marcar.setOnAction(e -> alternarItem());
        Button editarItem = new Button("Editar");
        editarItem.setOnAction(e -> editarItem());
        Button removerItem = new Button("Remover");
        removerItem.setOnAction(e -> removerItem());
        botoesChecklist.getChildren().addAll(adicionar, marcar, editarItem, removerItem);
        botaoPaginas.setOnAction(e -> atualizarPaginas());

        Label titulo = new Label("Atividade selecionada");
        titulo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        VBox coluna = new VBox(8, titulo, detalhes, botaoPaginas, tituloChecklist, checklist, botoesChecklist);
        coluna.setPrefWidth(330);
        return coluna;
    }

    private static String tipo(Atividade a) {
        if (a instanceof Prova p && p.isSubstitutiva()) {
            return "Prova substitutiva de " + p.getProvaSubstituida().getSigla();
        }
        if (a instanceof Prova p && p.getDisciplina().buscarSubstitutivaDe(p) != null) {
            return "Prova (tem substitutiva: " + p.getDisciplina().buscarSubstitutivaDe(p).getSigla() + ")";
        }
        return a.getTipoAtividade().getNome();
    }

    // =================================================================== atualização

    @Override
    public void atualizar() {
        recarregarFiltroDisciplina();
        recarregarTabela();
    }

    /** As disciplinas do filtro mudam quando muda o semestre ativo ou o "mostrar trancadas". */
    private void recarregarFiltroDisciplina() {
        montandoFiltros = true;
        Opcao<Disciplina> anterior = filtroDisciplina.getValue();
        List<Opcao<Disciplina>> opcoes = new ArrayList<>();
        opcoes.add(new Opcao<>("Todas as disciplinas", null));
        for (Disciplina d : disciplinasDoSemestre(mostrarTrancadas.isSelected())) {
            opcoes.add(new Opcao<>(d.getCodigo(), d));
        }
        filtroDisciplina.getItems().setAll(opcoes);
        filtroDisciplina.setValue(anterior != null && opcoes.contains(anterior) ? anterior : opcoes.get(0));
        montandoFiltros = false;
    }

    private void recarregarTabela() {
        if (montandoFiltros) {
            return;
        }
        Disciplina disciplina = valor(filtroDisciplina.getValue());
        Class<? extends Atividade> tipo = valor(filtroTipo.getValue());
        StatusAtividade status = valor(filtroStatus.getValue());
        Tabelas.recarregar(tabela, sistema.filtrarAtividades(disciplina, tipo, status, busca.getText(),
                mostrarTrancadas.isSelected()));
        mostrarDetalhes();
    }

    private static <T> T valor(Opcao<T> opcao) {
        return opcao == null ? null : opcao.valor();
    }

    private List<Disciplina> disciplinasDoSemestre(boolean incluirTrancadas) {
        Semestre ativo = sistema.getSemestreAtivo();
        List<Disciplina> lista = new ArrayList<>();
        if (ativo != null) {
            for (Disciplina d : ativo.getDisciplinas()) {
                if (incluirTrancadas || !d.isTrancada()) {
                    lista.add(d);
                }
            }
        }
        return lista;
    }

    private void mostrarDetalhes() {
        Atividade a = tabela.getSelectionModel().getSelectedItem();
        boolean avaliativa = a instanceof AtividadeAvaliativa;
        tituloChecklist.setVisible(avaliativa);
        tituloChecklist.setManaged(avaliativa);
        checklist.setVisible(avaliativa);
        checklist.setManaged(avaliativa);
        botoesChecklist.setVisible(avaliativa);
        botoesChecklist.setManaged(avaliativa);
        botaoPaginas.setVisible(a instanceof Leitura);
        botaoPaginas.setManaged(a instanceof Leitura);
        if (a == null) {
            detalhes.setText("Selecione uma atividade para ver os detalhes.");
            checklist.getItems().clear();
            return;
        }
        StringBuilder t = new StringBuilder();
        t.append(a.getTitulo()).append("\n").append(tipo(a)).append(" de ").append(a.getDisciplina());
        t.append("\nPrazo: ").append(Campos.formatar(a.getPrazo()))
                .append("  •  Prioridade: ").append(a.getPrioridade().getNome());
        t.append("\nStatus: ").append(a.getStatus().getNome())
                .append("  •  Progresso: ").append(Math.round(a.calcularProgresso() * 100)).append("%");
        if (a instanceof AtividadeAvaliativa av) {
            t.append("\nSigla: ").append(av.getSigla()).append("  •  Peso: ").append(Campos.formatar(av.getPeso()));
            t.append("\nNota: ").append(av.possuiNotaLancada() ? Campos.formatar(av.getNota()) : "ainda não lançada (aba Notas)");
        }
        if (a instanceof Prova p) {
            Prova substitutiva = p.getDisciplina().buscarSubstitutivaDe(p);
            if (p.isSubstitutiva()) {
                t.append("\nSubstitui a prova ").append(p.getProvaSubstituida().getSigla())
                        .append(": quando lançada, a nota desta entra no lugar da nota dela na média.");
            } else if (substitutiva != null) {
                t.append("\nTem substitutiva: ").append(substitutiva.getSigla())
                        .append(". Quando a nota dela for lançada, ela entra no lugar da nota desta na média.");
            }
            t.append("\nConteúdo: ").append(p.getConteudo().isEmpty() ? "—" : p.getConteudo());
            tituloChecklist.setText("Tópicos para revisar");
        } else if (a instanceof Trabalho tr) {
            t.append("\n").append(tr.isEmGrupo() ? "Em grupo" : "Individual")
                    .append("  •  Entrega: ").append(tr.getLocalEntrega().isEmpty() ? "—" : tr.getLocalEntrega());
            tituloChecklist.setText("Etapas");
        } else if (a instanceof Leitura l) {
            t.append("\nPáginas lidas: ").append(l.getPaginasLidas()).append(" de ").append(l.getTotalPaginas());
        }
        detalhes.setText(t.toString());
        if (a instanceof AtividadeAvaliativa av) {
            checklist.getItems().setAll(av.getChecklist());
        } else {
            checklist.getItems().clear();
        }
    }

    // =================================================================== cadastro (F14)

    /** Disciplina para um cadastro novo: lista as disciplinas não trancadas e já escolhe a do filtro. */
    private ComboBox<Disciplina> escolherDisciplina() {
        ComboBox<Disciplina> combo = new ComboBox<>();
        combo.getItems().setAll(disciplinasDoSemestre(false));
        Disciplina doFiltro = valor(filtroDisciplina.getValue());
        if (doFiltro != null && combo.getItems().contains(doFiltro)) {
            combo.setValue(doFiltro);
        } else if (!combo.getItems().isEmpty()) {
            combo.setValue(combo.getItems().get(0));
        }
        return combo;
    }

    private boolean haDisciplinas() {
        if (disciplinasDoSemestre(false).isEmpty()) {
            Avisos.informar("Nenhuma disciplina", "Cadastre uma disciplina (não trancada) no semestre ativo, "
                    + "na aba \"Semestres e disciplinas\".");
            return false;
        }
        return true;
    }

    private static ComboBox<Prioridade> escolherPrioridade(Prioridade inicial) {
        ComboBox<Prioridade> combo = new ComboBox<>();
        combo.getItems().setAll(Prioridade.values());
        combo.setValue(inicial);
        return combo;
    }

    private static Disciplina obrigatoria(ComboBox<Disciplina> combo) throws DadoInvalidoException {
        if (combo.getValue() == null) {
            throw new DadoInvalidoException("Escolha a disciplina.");
        }
        return combo.getValue();
    }

    private void novaProva() {
        if (!haDisciplinas()) {
            return;
        }
        ComboBox<Disciplina> disciplina = escolherDisciplina();
        TextField titulo = Campos.texto("");
        DatePicker prazo = Campos.data(LocalDate.now().plusDays(7));
        ComboBox<Prioridade> prioridade = escolherPrioridade(Prioridade.ALTA);
        TextField sigla = Campos.numero("P1");
        TextField peso = Campos.numero("0");
        TextField conteudoProva = Campos.texto("");
        CheckBox substitutiva = new CheckBox("É substitutiva de outra prova");
        ComboBox<Opcao<Prova>> substituida = new ComboBox<>();
        Runnable carregarProvas = () -> {
            List<Opcao<Prova>> provas = new ArrayList<>();
            if (disciplina.getValue() != null) {
                for (Atividade a : disciplina.getValue().getAtividades()) {
                    if (a instanceof Prova p && !p.isSubstitutiva()) {
                        provas.add(new Opcao<>(p.getSigla() + " – " + p.getTitulo(), p));
                    }
                }
            }
            substituida.getItems().setAll(provas);
        };
        carregarProvas.run();
        disciplina.setOnAction(e -> carregarProvas.run());

        Formulario f = new Formulario("Nova prova")
                .campo("Disciplina", disciplina)
                .campo("Título", titulo)
                .campo("Data", prazo)
                .campo("Prioridade", prioridade)
                .campo("Sigla", sigla)
                .dica("Usada nas fórmulas de média (ex.: P1, P2). Letras e números, começando por letra.")
                .campo("Peso (0 a 100)", peso)
                .campo("Conteúdo", conteudoProva)
                .campo("", substitutiva)
                .campo("Substitui", substituida)
                .dica("A substitutiva não tem peso próprio: a nota dela entra no lugar da prova substituída.");
        abrirFormulario(f, () -> {
            Disciplina d = obrigatoria(disciplina);
            LocalDate data = Campos.data(prazo, "Data", true);
            if (substitutiva.isSelected()) {
                Prova alvo = valor(substituida.getValue());
                d.cadastrarProvaSubstitutiva(titulo.getText(), data, prioridade.getValue(), sigla.getText(),
                        conteudoProva.getText(), alvo);
            } else {
                d.cadastrarProva(titulo.getText(), data, prioridade.getValue(), sigla.getText(),
                        Campos.decimal(peso, "Peso"), conteudoProva.getText());
            }
        });
    }

    private void novoTrabalho() {
        if (!haDisciplinas()) {
            return;
        }
        ComboBox<Disciplina> disciplina = escolherDisciplina();
        TextField titulo = Campos.texto("");
        DatePicker prazo = Campos.data(LocalDate.now().plusDays(14));
        ComboBox<Prioridade> prioridade = escolherPrioridade(Prioridade.MEDIA);
        TextField sigla = Campos.numero("T1");
        TextField peso = Campos.numero("0");
        CheckBox emGrupo = new CheckBox("Em grupo");
        TextField local = Campos.texto("");
        Formulario f = new Formulario("Novo trabalho")
                .campo("Disciplina", disciplina)
                .campo("Título", titulo)
                .campo("Prazo de entrega", prazo)
                .campo("Prioridade", prioridade)
                .campo("Sigla", sigla)
                .dica("Usada nas fórmulas de média (ex.: T1, T2).")
                .campo("Peso (0 a 100)", peso)
                .campo("", emGrupo)
                .campo("Onde entregar", local);
        abrirFormulario(f, () -> obrigatoria(disciplina).cadastrarTrabalho(titulo.getText(),
                Campos.data(prazo, "Prazo de entrega", true), prioridade.getValue(), sigla.getText(),
                Campos.decimal(peso, "Peso"), emGrupo.isSelected(), local.getText()));
    }

    private void novaLeitura() {
        if (!haDisciplinas()) {
            return;
        }
        ComboBox<Disciplina> disciplina = escolherDisciplina();
        TextField titulo = Campos.texto("");
        DatePicker prazo = Campos.data(LocalDate.now().plusDays(7));
        ComboBox<Prioridade> prioridade = escolherPrioridade(Prioridade.BAIXA);
        TextField total = Campos.numero("");
        TextField lidas = Campos.numero("0");
        Formulario f = new Formulario("Nova leitura")
                .campo("Disciplina", disciplina)
                .campo("Título", titulo)
                .campo("Prazo", prazo)
                .campo("Prioridade", prioridade)
                .campo("Total de páginas", total)
                .campo("Páginas já lidas", lidas);
        abrirFormulario(f, () -> obrigatoria(disciplina).cadastrarLeitura(titulo.getText(),
                Campos.data(prazo, "Prazo", true), prioridade.getValue(), Campos.inteiro(total, "Total de páginas"),
                Campos.inteiro(lidas, "Páginas já lidas")));
    }

    // =================================================================== edição, remoção, conclusão (F15 a F17)

    private void editar() {
        Atividade a = selecionado(tabela, "uma atividade");
        if (a == null) {
            return;
        }
        TextField titulo = Campos.texto(a.getTitulo());
        DatePicker prazo = Campos.data(a.getPrazo());
        ComboBox<Prioridade> prioridade = escolherPrioridade(a.getPrioridade());
        Formulario f = new Formulario("Editar " + a.getTitulo())
                .campo("Título", titulo)
                .campo("Prazo", prazo)
                .campo("Prioridade", prioridade);

        if (a instanceof Prova p) {
            TextField peso = Campos.numero(Campos.formatar(p.getPeso()));
            peso.setDisable(p.isSubstitutiva());
            TextField conteudoProva = Campos.texto(p.getConteudo());
            f.campo("Peso (0 a 100)", peso).campo("Conteúdo", conteudoProva);
            abrirFormulario(f, () -> {
                // Confere tudo antes de mudar qualquer campo: se algo estiver errado, nada fica pela metade.
                double novoPeso = p.isSubstitutiva() ? 0 : Campos.decimal(peso, "Peso");
                LocalDate novoPrazo = Campos.data(prazo, "Prazo", true);
                p.conferirPeso(novoPeso);
                p.editarDadosBasicos(titulo.getText(), novoPrazo, prioridade.getValue());
                p.setPeso(novoPeso);
                p.setConteudo(conteudoProva.getText());
            });
        } else if (a instanceof Trabalho tr) {
            TextField peso = Campos.numero(Campos.formatar(tr.getPeso()));
            CheckBox emGrupo = new CheckBox("Em grupo");
            emGrupo.setSelected(tr.isEmGrupo());
            TextField local = Campos.texto(tr.getLocalEntrega());
            f.campo("Peso (0 a 100)", peso).campo("", emGrupo).campo("Onde entregar", local);
            abrirFormulario(f, () -> {
                double novoPeso = Campos.decimal(peso, "Peso");
                LocalDate novoPrazo = Campos.data(prazo, "Prazo", true);
                tr.conferirPeso(novoPeso);
                tr.editarDadosBasicos(titulo.getText(), novoPrazo, prioridade.getValue());
                tr.setPeso(novoPeso);
                tr.setEmGrupo(emGrupo.isSelected());
                tr.setLocalEntrega(local.getText());
            });
        } else if (a instanceof Leitura l) {
            TextField total = Campos.numero(String.valueOf(l.getTotalPaginas()));
            TextField lidas = Campos.numero(String.valueOf(l.getPaginasLidas()));
            f.campo("Total de páginas", total).campo("Páginas lidas", lidas);
            abrirFormulario(f, () -> {
                int novoTotal = Campos.inteiro(total, "Total de páginas");
                int novasLidas = Campos.inteiro(lidas, "Páginas lidas");
                LocalDate novoPrazo = Campos.data(prazo, "Prazo", true);
                Leitura.validarPaginas(novoTotal, novasLidas);
                l.editarDadosBasicos(titulo.getText(), novoPrazo, prioridade.getValue());
                l.atualizarPaginas(novoTotal, novasLidas);
            });
        }
    }

    private void remover() {
        Atividade a = selecionado(tabela, "uma atividade");
        if (a != null && confirmar("Remover \"" + a.getTitulo() + "\"?",
                "O checklist e a nota dela também serão apagados. Isso não pode ser desfeito.")) {
            executar(() -> a.getDisciplina().removerAtividade(a.getId()));
        }
    }

    private void concluirOuReabrir() {
        Atividade a = selecionado(tabela, "uma atividade");
        if (a == null) {
            return;
        }
        if (a.isMarcadaComoConcluida()) {
            executar(a::reabrir);
            if (a.estaEncerrada()) {
                Avisos.informar("A atividade continua concluída", a instanceof Leitura
                        ? "Todas as páginas já foram lidas. Diminua as páginas lidas para reabrir."
                        : "Ela já tem nota lançada. Remova a nota na aba Notas para reabrir.");
            }
        } else if (a.estaEncerrada()) {
            Avisos.informar("A atividade já está concluída", a instanceof Leitura
                    ? "Todas as páginas foram lidas." : "Ela já tem nota lançada.");
        } else {
            executar(a::concluir);
        }
    }

    // =================================================================== checklist (F18) e páginas (F19)

    private AtividadeAvaliativa avaliativaSelecionada() {
        return tabela.getSelectionModel().getSelectedItem() instanceof AtividadeAvaliativa av ? av : null;
    }

    private int itemSelecionado() {
        int indice = checklist.getSelectionModel().getSelectedIndex();
        if (indice < 0) {
            Avisos.informar("Nada selecionado", "Selecione um item do checklist.");
        }
        return indice;
    }

    private void adicionarItem() {
        AtividadeAvaliativa av = avaliativaSelecionada();
        if (av == null) {
            return;
        }
        TextField descricao = Campos.texto("");
        abrirFormulario(new Formulario("Novo item de " + av.getTitulo()).campo("Descrição", descricao),
                () -> av.adicionarItem(descricao.getText()));
    }

    private void alternarItem() {
        AtividadeAvaliativa av = avaliativaSelecionada();
        int i = itemSelecionado();
        if (av != null && i >= 0) {
            executar(() -> av.alternarItem(i, !av.getChecklist().get(i).isConcluido()));
        }
    }

    private void editarItem() {
        AtividadeAvaliativa av = avaliativaSelecionada();
        int i = itemSelecionado();
        if (av == null || i < 0) {
            return;
        }
        TextField descricao = Campos.texto(av.getChecklist().get(i).getDescricao());
        abrirFormulario(new Formulario("Editar item").campo("Descrição", descricao),
                () -> av.editarItem(i, descricao.getText()));
    }

    private void removerItem() {
        AtividadeAvaliativa av = avaliativaSelecionada();
        int i = itemSelecionado();
        if (av != null && i >= 0) {
            executar(() -> av.removerItem(i));
        }
    }

    private void atualizarPaginas() {
        if (!(tabela.getSelectionModel().getSelectedItem() instanceof Leitura l)) {
            return;
        }
        TextField lidas = Campos.numero(String.valueOf(l.getPaginasLidas()));
        abrirFormulario(new Formulario("Páginas lidas de " + l.getTitulo())
                        .campo("Páginas lidas", lidas)
                        .dica("Total: " + l.getTotalPaginas() + " páginas. Com todas lidas, a leitura fica concluída."),
                () -> l.atualizarPaginasLidas(Campos.inteiro(lidas, "Páginas lidas")));
    }
}
