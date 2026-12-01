package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.biblioteca.Apostila;
import br.unicamp.ic.mc322.biblioteca.ListaExercicios;
import br.unicamp.ic.mc322.biblioteca.Livro;
import br.unicamp.ic.mc322.biblioteca.MaterialBiblioteca;
import br.unicamp.ic.mc322.biblioteca.PastaBiblioteca;
import br.unicamp.ic.mc322.biblioteca.TipoMaterial;
import br.unicamp.ic.mc322.exceptions.ArquivoPdfInvalidoException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Semestre;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Aba "Biblioteca": navegar pelas pastas como num explorador de arquivos (F46), adicionar um PDF na
 * pasta de uma disciplina (F47), listar os materiais com filtro por tipo (F48), abrir no leitor (F49)
 * e remover (F50). As pastas (semestre → disciplina) são criadas pelo sistema junto com os semestres
 * e as disciplinas, então aqui só se navega por elas.
 */
public final class BibliotecaController extends ControladorDeAba {
    private final VBox conteudo = new VBox(10);
    private final HBox caminho = new HBox(4);
    private final Button voltar = new Button("◀ Voltar");
    private final ListView<Opcao<PastaBiblioteca>> pastas = new ListView<>();
    private final ComboBox<Opcao<TipoMaterial>> filtroTipo = new ComboBox<>();
    private final TableView<MaterialBiblioteca> tabela = Tabelas.nova("Nenhum material nesta pasta.");
    private final Label detalhes = new Label();
    private final Label dicaAdicionar = new Label();
    private final Button adicionar = new Button("Adicionar PDF");
    private final Button abrir = new Button("Abrir PDF");
    private final Button editar = new Button("Editar");
    private final Button remover = new Button("Remover");

    /** Pasta em que o usuário está. Começa na raiz da biblioteca. */
    private PastaBiblioteca atual;

    public BibliotecaController(EstudaiSistema sistema) {
        super(sistema);
        conteudo.setPadding(new Insets(12));
        voltar.setOnAction(e -> abrirPasta(atual.voltarPastaPai()));

        pastas.setPlaceholder(new Label("Nenhuma subpasta."));
        pastas.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                abrirPastaSelecionada();
            }
        });
        Button abrirPasta = new Button("Abrir pasta");
        abrirPasta.setOnAction(e -> abrirPastaSelecionada());
        VBox colunaPastas = new VBox(8, titulo("Pastas"), pastas, abrirPasta);
        VBox.setVgrow(pastas, Priority.ALWAYS);
        colunaPastas.setPrefWidth(280);

        filtroTipo.getItems().add(new Opcao<>("Todos os tipos", null));
        for (TipoMaterial t : TipoMaterial.values()) {
            filtroTipo.getItems().add(new Opcao<>(t.getNome(), t));
        }
        filtroTipo.setValue(filtroTipo.getItems().get(0));
        filtroTipo.setOnAction(e -> atualizar());

        Tabelas.colunas(tabela, List.of(
                Tabelas.coluna("Tipo", m -> m.getTipoMaterial().getNome()),
                Tabelas.coluna("Adicionado em", m -> Campos.formatar(m.getDataAdicao())),
                Tabelas.coluna("Material", MaterialBiblioteca::getDescricaoDetalhada)));
        tabela.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> mostrarDetalhes());
        tabela.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                abrirPdf();
            }
        });
        detalhes.setWrapText(true);
        dicaAdicionar.setWrapText(true);
        adicionar.setOnAction(e -> adicionarMaterial());
        abrir.setOnAction(e -> abrirPdf());
        editar.setOnAction(e -> editarMaterial());
        remover.setOnAction(e -> removerMaterial());

        VBox colunaMateriais = new VBox(8, titulo("Materiais"), new HBox(8, new Label("Tipo:"), filtroTipo),
                tabela, detalhes, new HBox(6, adicionar, abrir, editar, remover), dicaAdicionar);
        VBox.setVgrow(tabela, Priority.ALWAYS);
        HBox.setHgrow(colunaMateriais, Priority.ALWAYS);

        HBox colunas = new HBox(16, colunaPastas, colunaMateriais);
        VBox.setVgrow(colunas, Priority.ALWAYS);
        conteudo.getChildren().addAll(new HBox(10, voltar, caminho), colunas);
    }

    @Override
    public String getTitulo() {
        return "Biblioteca";
    }

    @Override
    public Node getConteudo() {
        return conteudo;
    }

    // =================================================================== navegação (F46)

    private void abrirPasta(PastaBiblioteca p) {
        atual = p;
        atualizar();
    }

    private void abrirPastaSelecionada() {
        Opcao<PastaBiblioteca> escolhida = pastas.getSelectionModel().getSelectedItem();
        if (escolhida == null) {
            Avisos.informar("Nada selecionado", "Selecione uma pasta na lista.");
            return;
        }
        abrirPasta(escolhida.valor());
    }

    @Override
    public void atualizar() {
        PastaBiblioteca raiz = sistema.getBibliotecaRaiz();
        // A pasta atual pode ter deixado de existir (semestre ou disciplina removidos ou renomeados em
        // outra aba): nesse caso, sobe até a primeira pasta que ainda está na biblioteca.
        while (atual != null && !estaNaBiblioteca(atual, raiz)) {
            atual = atual.getPastaPai();
        }
        if (atual == null) {
            atual = raiz;
        }
        voltar.setDisable(atual == raiz);
        montarCaminho();

        Opcao<PastaBiblioteca> selecionada = pastas.getSelectionModel().getSelectedItem();
        List<Opcao<PastaBiblioteca>> itens = new ArrayList<>();
        for (PastaBiblioteca sub : atual.getSubpastas()) {
            itens.add(new Opcao<>(nomeDe(sub) + resumoDe(sub), sub));
        }
        pastas.getItems().setAll(itens);
        for (Opcao<PastaBiblioteca> item : itens) {
            if (selecionada != null && item.valor() == selecionada.valor()) {
                pastas.getSelectionModel().select(item);   // a atualização de cada minuto não perde a seleção
            }
        }

        TipoMaterial tipo = filtroTipo.getValue() == null ? null : filtroTipo.getValue().valor();
        Tabelas.recarregar(tabela, atual.listarMateriais(tipo));

        boolean podeAdicionar = disciplinaDaPasta(atual) != null;
        adicionar.setDisable(!podeAdicionar);
        dicaAdicionar.setText(podeAdicionar ? ""
                : "Para adicionar um PDF, entre na pasta de uma disciplina (Biblioteca › semestre › disciplina).");
        mostrarDetalhes();
    }

    /** O caminho atual, com um botão para cada pasta: clicar num deles volta direto para ela. */
    private void montarCaminho() {
        List<PastaBiblioteca> doTopo = new ArrayList<>();
        for (PastaBiblioteca p = atual; p != null; p = p.getPastaPai()) {
            doTopo.add(0, p);
        }
        caminho.getChildren().clear();
        for (int i = 0; i < doTopo.size(); i++) {
            PastaBiblioteca p = doTopo.get(i);
            if (i > 0) {
                caminho.getChildren().add(new Label("›"));
            }
            Button parte = new Button(nomeDe(p));
            parte.setOnAction(e -> abrirPasta(p));
            if (p == atual) {
                parte.setStyle("-fx-font-weight: bold;");
            }
            caminho.getChildren().add(parte);
        }
    }

    private static boolean estaNaBiblioteca(PastaBiblioteca p, PastaBiblioteca raiz) {
        while (p.getPastaPai() != null) {
            if (!p.getPastaPai().getSubpastas().contains(p)) {
                return false;
            }
            p = p.getPastaPai();
        }
        return p == raiz;
    }

    /**
     * No disco, os nomes das pastas ficam sem acentos ("2026 - 2o semestre"). Na tela, mostra o nome
     * do semestre ou da disciplina dona da pasta.
     */
    private String nomeDe(PastaBiblioteca p) {
        if (p.getPastaPai() == null) {
            return "Biblioteca";
        }
        for (Semestre s : sistema.getSemestres()) {
            if (sistema.getBibliotecaRaiz().abrirSubpasta(s.getRotulo()) == p) {
                return s.getRotulo();
            }
        }
        Disciplina d = disciplinaDaPasta(p);
        return d == null ? p.getNome() : d.getCodigo() + " – " + d.getNome();
    }

    private Disciplina disciplinaDaPasta(PastaBiblioteca p) {
        for (Semestre s : sistema.getSemestres()) {
            for (Disciplina d : s.getDisciplinas()) {
                if (d.getPastaDisciplina() == p) {
                    return d;
                }
            }
        }
        return null;
    }

    private static String resumoDe(PastaBiblioteca p) {
        int n = p.getMateriais().size();
        int sub = p.getSubpastas().size();
        if (sub > 0) {
            return "   (" + sub + (sub == 1 ? " pasta)" : " pastas)");
        }
        return "   (" + n + (n == 1 ? " material)" : " materiais)");
    }

    // =================================================================== materiais (F47 a F50)

    private void mostrarDetalhes() {
        MaterialBiblioteca m = tabela.getSelectionModel().getSelectedItem();
        abrir.setDisable(m == null);
        editar.setDisable(m == null);
        remover.setDisable(m == null);
        if (m == null) {
            detalhes.setText("Selecione um material. Clique duas vezes para abrir o PDF.");
            return;
        }
        Path original = m.getCaminhoArquivoOriginal();
        detalhes.setText("Cópia guardada pelo Estudaí: " + m.getCaminhoArquivoCopia()
                + (original == null ? "" : "\nArquivo original: " + original));
    }

    /** F47: escolher o PDF, o tipo e os detalhes. O sistema valida e copia o arquivo para a pasta. */
    private void adicionarMaterial() {
        PastaBiblioteca pasta = atual;
        TextField arquivo = Campos.texto("");
        arquivo.setPrefWidth(320);
        TextField titulo = Campos.texto("");
        Button escolher = new Button("Escolher PDF...");
        escolher.setOnAction(e -> {
            FileChooser seletor = new FileChooser();
            seletor.setTitle("Escolha o PDF");
            seletor.getExtensionFilters().add(new FileChooser.ExtensionFilter("Arquivos PDF", "*.pdf"));
            File escolhido = seletor.showOpenDialog(escolher.getScene().getWindow());
            if (escolhido != null) {
                arquivo.setText(escolhido.getAbsolutePath());
                if (titulo.getText().isBlank()) {
                    titulo.setText(semExtensao(escolhido.getName()));
                }
            }
        });

        ComboBox<TipoMaterial> tipo = new ComboBox<>();
        tipo.getItems().setAll(TipoMaterial.values());
        tipo.setValue(TipoMaterial.APOSTILA);
        CamposDoTipo detalhesDoTipo = new CamposDoTipo(null);
        tipo.setOnAction(e -> detalhesDoTipo.habilitar(tipo.getValue()));
        detalhesDoTipo.habilitar(tipo.getValue());

        Formulario f = new Formulario("Adicionar PDF em " + nomeDe(pasta))
                .campo("Arquivo", new HBox(6, arquivo, escolher))
                .campo("Tipo", tipo)
                .campo("Título", titulo)
                .dica("Se ficar vazio, o título é o nome do arquivo.");
        detalhesDoTipo.colocarEm(f);
        f.dica("O Estudaí guarda uma cópia do PDF na pasta dele; o seu arquivo original não é alterado.");
        abrirFormulario(f, () -> {
            Path pdf = caminhoDoPdf(arquivo);
            detalhesDoTipo.conferir(tipo.getValue());   // erros nos detalhes aparecem antes de copiar o arquivo
            MaterialBiblioteca m = pasta.adicionarMaterial(pdf, tipo.getValue(), titulo.getText());
            detalhesDoTipo.aplicarEm(m);
        });
    }

    /** Edita o título e os detalhes do tipo (o tipo e o arquivo não mudam). */
    private void editarMaterial() {
        MaterialBiblioteca m = selecionado(tabela, "um material");
        if (m == null) {
            return;
        }
        TextField titulo = Campos.texto(m.getTitulo());
        CamposDoTipo detalhesDoTipo = new CamposDoTipo(m);
        detalhesDoTipo.habilitar(m.getTipoMaterial());
        Formulario f = new Formulario("Editar " + m.getTipoMaterial().getNome().toLowerCase())
                .campo("Título", titulo)
                .dica("Se ficar vazio, o título volta a ser o nome do arquivo.");
        detalhesDoTipo.colocarEm(f);
        abrirFormulario(f, () -> {
            detalhesDoTipo.conferir(m.getTipoMaterial());
            m.setTitulo(titulo.getText());
            detalhesDoTipo.aplicarEm(m);
        });
    }

    /** F49. Abrir não muda os dados, então não precisa gravar: só mostra o erro, se houver. */
    private void abrirPdf() {
        MaterialBiblioteca m = selecionado(tabela, "um material");
        if (m == null) {
            return;
        }
        try {
            m.abrirNoLeitor();
        } catch (ArquivoPdfInvalidoException | RuntimeException e) {
            mostrarErro(e);
        }
    }

    /** F50 */
    private void removerMaterial() {
        MaterialBiblioteca m = selecionado(tabela, "um material");
        if (m == null) {
            return;
        }
        PastaBiblioteca pasta = atual;
        if (confirmar("Remover \"" + m.getTitulo() + "\" da biblioteca?",
                "A cópia guardada pelo Estudaí será apagada. O seu arquivo original, se ainda existir, continua onde está.")) {
            executar(() -> pasta.removerMaterial(m));
        }
    }

    private static Path caminhoDoPdf(TextField arquivo) throws ArquivoPdfInvalidoException {
        if (arquivo.getText().isBlank()) {
            throw new ArquivoPdfInvalidoException("Escolha o arquivo PDF.");
        }
        try {
            return Path.of(arquivo.getText().trim());
        } catch (InvalidPathException e) {
            throw new ArquivoPdfInvalidoException("O caminho do arquivo não é válido: " + arquivo.getText());
        }
    }

    private static String semExtensao(String nomeArquivo) {
        return nomeArquivo.toLowerCase().endsWith(".pdf")
                ? nomeArquivo.substring(0, nomeArquivo.length() - 4) : nomeArquivo;
    }

    /**
     * Os campos de detalhe de cada tipo de material, usados nos formulários de adicionar e de editar.
     * Todos aparecem no formulário; os que não são do tipo escolhido ficam desabilitados.
     */
    private static final class CamposDoTipo {
        private final TextField autor;
        private final TextField edicao;
        private final TextField topico;
        private final TextField numeroLista;
        private final CheckBox gabarito = new CheckBox("Tem gabarito");

        /** Com um material, os campos começam com os valores dele; com null, vazios. */
        CamposDoTipo(MaterialBiblioteca m) {
            autor = Campos.texto(m instanceof Livro l ? l.getAutor() : "");
            edicao = Campos.numero(m instanceof Livro l && l.getEdicao() > 0 ? String.valueOf(l.getEdicao()) : "");
            topico = Campos.texto(m instanceof Apostila a ? a.getTopicoReferencia() : "");
            numeroLista = Campos.numero(m instanceof ListaExercicios le && le.getNumeroLista() > 0
                    ? String.valueOf(le.getNumeroLista()) : "");
            gabarito.setSelected(m instanceof ListaExercicios le && le.isPossuiGabarito());
        }

        void colocarEm(Formulario f) {
            f.campo("Autor (livro)", autor)
                    .campo("Edição (livro)", edicao)
                    .campo("Tópico (apostila)", topico)
                    .campo("Número (lista)", numeroLista)
                    .campo("", gabarito);
        }

        void habilitar(TipoMaterial tipo) {
            autor.setDisable(tipo != TipoMaterial.LIVRO);
            edicao.setDisable(tipo != TipoMaterial.LIVRO);
            topico.setDisable(tipo != TipoMaterial.APOSTILA);
            numeroLista.setDisable(tipo != TipoMaterial.LISTA);
            gabarito.setDisable(tipo != TipoMaterial.LISTA);
        }

        /** Confere os números antes de qualquer mudança, para nada ficar pela metade. */
        void conferir(TipoMaterial tipo) throws DadoInvalidoException {
            if (tipo == TipoMaterial.LIVRO) {
                inteiroOpcional(edicao, "Edição");
            } else if (tipo == TipoMaterial.LISTA) {
                inteiroOpcional(numeroLista, "Número da lista");
            }
        }

        void aplicarEm(MaterialBiblioteca m) throws DadoInvalidoException {
            if (m instanceof Livro l) {
                l.setAutor(autor.getText());
                l.setEdicao(inteiroOpcional(edicao, "Edição"));
            } else if (m instanceof Apostila a) {
                a.setTopicoReferencia(topico.getText());
            } else if (m instanceof ListaExercicios le) {
                le.setNumeroLista(inteiroOpcional(numeroLista, "Número da lista"));
                le.setPossuiGabarito(gabarito.isSelected());
            }
        }

        /** Vazio vale 0 ("não informado"); senão, um inteiro de 1 em diante. */
        private static int inteiroOpcional(TextField campo, String nome) throws DadoInvalidoException {
            if (campo.getText().isBlank()) {
                return 0;
            }
            int valor = Campos.inteiro(campo, nome);
            if (valor < 1) {
                throw new DadoInvalidoException(nome + " precisa ser 1 ou mais (ou fique vazio).");
            }
            return valor;
        }
    }
}
