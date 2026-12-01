package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.EstudaiSistema;
import br.unicamp.ic.mc322.exceptions.EstudaiException;
import javafx.scene.Node;
import javafx.scene.control.Label;

/**
 * Base de todas as abas da janela. Cada aba monta o próprio conteúdo e sabe se atualizar a partir
 * do EstudaiSistema (a fachada do modelo).
 *
 * Toda ação do usuário que altera dados passa por executar(...), que concentra três regras:
 * erros viram um aviso na tela (F42) em vez de derrubar o programa; os dados são salvos a cada
 * alteração (F39); e todas as abas são atualizadas, para refletirem a mudança.
 */
public abstract class ControladorDeAba {
    protected final EstudaiSistema sistema;
    private Runnable aoAlterarDados = () -> { };

    protected ControladorDeAba(EstudaiSistema sistema) {
        this.sistema = sistema;
    }

    /** Texto da aba. */
    public abstract String getTitulo();

    /** O que aparece dentro da aba (montado uma vez, no construtor). */
    public abstract Node getConteudo();

    /** Atualiza o que está na tela com os dados atuais. Chamado depois de cada alteração e a cada minuto. */
    public abstract void atualizar();

    /** O MainController avisa aqui o que fazer depois de uma alteração (atualizar todas as abas). */
    void setAoAlterarDados(Runnable aoAlterarDados) {
        this.aoAlterarDados = aoAlterarDados;
    }

    /** Uma ação do usuário que pode falhar com uma exceção do Estudaí. */
    @FunctionalInterface
    protected interface AcaoDoUsuario {
        void executar() throws EstudaiException;
    }

    /**
     * Executa uma ação que altera dados. Se der erro, mostra o aviso. Em qualquer caso, salva e atualiza
     * as abas: algumas ações avisam um problema depois de já terem mudado algo (por exemplo, remover uma
     * disciplina cujo PDF estava aberto), e salvar de novo dados que não mudaram não faz mal.
     */
    protected void executar(AcaoDoUsuario acao) {
        try {
            acao.executar();
        } catch (EstudaiException | RuntimeException e) {
            mostrarErro(e);
        }
        salvarEAtualizar();
    }

    /**
     * Abre um formulário. Se o usuário confirmar e a ação der certo, salva e atualiza as abas.
     * Erros aparecem com o formulário ainda aberto (ver Formulario).
     */
    protected void abrirFormulario(Formulario formulario, AcaoDoUsuario aoConfirmar) {
        if (formulario.mostrar(aoConfirmar)) {
            salvarEAtualizar();
        }
    }

    /** Pede confirmação antes de uma ação que não pode ser desfeita (remover, trancar...). */
    protected boolean confirmar(String pergunta, String detalhes) {
        return Avisos.confirmar(pergunta, detalhes);
    }

    /** Devolve o item selecionado na tabela, ou avisa e devolve null se nenhum estiver selecionado. */
    protected <T> T selecionado(javafx.scene.control.TableView<T> tabela, String oQueSelecionar) {
        T item = tabela.getSelectionModel().getSelectedItem();
        if (item == null) {
            Avisos.informar("Nada selecionado", "Selecione " + oQueSelecionar + " na lista.");
        }
        return item;
    }

    /** Título de uma seção da aba, em negrito. */
    protected static Label titulo(String texto) {
        Label rotulo = new Label(texto);
        rotulo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        return rotulo;
    }

    /** Mostra um erro numa caixa de alerta (F42). */
    protected void mostrarErro(Exception e) {
        Avisos.erro("Não foi possível concluir a ação", Avisos.mensagemDe(e));
    }

    private void salvarEAtualizar() {
        try {
            sistema.salvarDados();
        } catch (EstudaiException | RuntimeException e) {
            Avisos.erro("Não foi possível salvar", Avisos.mensagemDe(e));
        }
        aoAlterarDados.run();
    }
}
