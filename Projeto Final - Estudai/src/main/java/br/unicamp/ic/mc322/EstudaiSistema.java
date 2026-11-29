package br.unicamp.ic.mc322;

import br.unicamp.ic.mc322.atividades.Atividade;
import br.unicamp.ic.mc322.biblioteca.PastaBiblioteca;
import br.unicamp.ic.mc322.exceptions.ArquivoCorrompidoException;
import br.unicamp.ic.mc322.exceptions.ArquivoPdfInvalidoException;
import br.unicamp.ic.mc322.exceptions.ConflitoDeHorarioException;
import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import br.unicamp.ic.mc322.exceptions.FormulaInvalidaException;
import br.unicamp.ic.mc322.exceptions.PrazoInvalidoException;
import br.unicamp.ic.mc322.model.Configuracao;
import br.unicamp.ic.mc322.model.Disciplina;
import br.unicamp.ic.mc322.model.Semestre;
import br.unicamp.ic.mc322.model.SituacaoDisciplina;
import br.unicamp.ic.mc322.model.StatusAtividade;
import br.unicamp.ic.mc322.notificacoes.Notificacao;
import br.unicamp.ic.mc322.ordenacao.EstrategiaOrdenacaoAtividade;
import br.unicamp.ic.mc322.ordenacao.OrdenacaoPorPrazo;
import br.unicamp.ic.mc322.persistencia.PersistenciaCSV;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fachada do sistema: guarda os semestres, o semestre ativo, a biblioteca, as configurações
 * e as notificações. É por aqui que a interface gráfica conversa com o modelo.
 */
public class EstudaiSistema {
    private final List<Semestre> semestres = new ArrayList<>();
    private Semestre semestreAtivo;
    private Configuracao configuracao = new Configuracao();
    private PastaBiblioteca bibliotecaRaiz;
    /** Chaves das notificações que o usuário dispensou (gravadas em notificacoes_lidas.csv). */
    private final Set<String> chavesNotificacoesLidas = new LinkedHashSet<>();
    private EstrategiaOrdenacaoAtividade ordenadorAtividades = new OrdenacaoPorPrazo();
    private final PersistenciaCSV persistencia;
    /** Só fica true depois que carregarDados leu os arquivos. Protege contra salvar por cima com dados vazios. */
    private boolean dadosCarregados;

    public EstudaiSistema(PersistenciaCSV persistencia) {
        this.persistencia = persistencia;
        this.bibliotecaRaiz = new PastaBiblioteca("Biblioteca", persistencia.getDiretorioBiblioteca(), null);
    }

    // =================================================================== arquivos

    /**
     * F38: carrega tudo. Precisa ser chamado ao abrir o programa, antes de qualquer salvarDados.
     *
     * Se algumas linhas estavam com problema, os dados válidos ficam carregados e a exceção lista
     * o que foi pulado, para a interface avisar o usuário (isDadosCarregados() fica true).
     * Se um arquivo inteiro não pôde ser lido, nada muda na memória, isDadosCarregados() fica false
     * e salvarDados recusa gravar, para não apagar os arquivos do usuário.
     */
    public void carregarDados() throws ArquivoCorrompidoException {
        persistencia.limparAvisos();
        persistencia.criarPastaEArquivosIniciais();
        // Lê tudo primeiro em variáveis locais: se algo falhar no meio, a memória não fica pela metade.
        Configuracao cfgLida = persistencia.carregarConfiguracao();
        List<Semestre> semestresLidos = persistencia.carregarSemestres();
        Set<String> lidasLidas = persistencia.carregarNotificacoesLidas();
        PastaBiblioteca bibliotecaLida = persistencia.carregarBiblioteca();

        configuracao = cfgLida;
        semestres.clear();
        semestres.addAll(semestresLidos);
        chavesNotificacoesLidas.clear();
        chavesNotificacoesLidas.addAll(lidasLidas);
        bibliotecaRaiz = bibliotecaLida;
        dadosCarregados = true;
        for (Semestre s : semestres) {
            for (Disciplina d : s.getDisciplinas()) {
                d.setPastaDisciplina(pastaDa(s, d));
            }
        }
        semestreAtivo = null;
        for (Semestre s : semestres) {
            if (s.getId().equals(configuracao.getIdSemestreAtivo())) {
                semestreAtivo = s;
            }
        }
        if (semestres.isEmpty()) {
            criarSemestreInicialEmBranco();
        } else if (semestreAtivo == null) {
            semestreAtivo = semestres.get(semestres.size() - 1);
        }
        if (!persistencia.getAvisos().isEmpty()) {
            throw new ArquivoCorrompidoException("Foram encontrados problemas nos arquivos de dados (o que estava certo foi carregado):\n- "
                    + String.join("\n- ", persistencia.getAvisos()));
        }
    }

    /** F39. Recusa gravar se os dados não foram carregados, para não substituir os arquivos por dados vazios. */
    public void salvarDados() throws ArquivoCorrompidoException {
        if (!dadosCarregados) {
            throw new ArquivoCorrompidoException("Os dados não foram carregados, então nada foi salvo, para não "
                    + "apagar os seus arquivos. Resolva o problema indicado ao abrir o programa e abra de novo.");
        }
        configuracao.setIdSemestreAtivo(semestreAtivo == null ? null : semestreAtivo.getId());
        persistencia.salvarTudo(semestres, configuracao, chavesNotificacoesLidas, bibliotecaRaiz);
    }

    // =================================================================== semestres

    /** F1 */
    public Semestre cadastrarSemestre(int ano, int num, LocalDate ini, LocalDate fim, LocalDate lim)
            throws PrazoInvalidoException, DadoInvalidoException {
        verificarDuplicado(ano, num, null);
        Semestre s = new Semestre(ano, num, ini, fim, lim);
        semestres.add(s);
        bibliotecaRaiz.criarSubpasta(s.getRotulo());
        if (semestreAtivo == null) {
            semestreAtivo = s;
        }
        return s;
    }

    /** F2. Se ano ou número mudarem, a pasta do semestre na biblioteca é renomeada junto, com os PDFs. */
    public void editarSemestre(Semestre s, int ano, int num, LocalDate ini, LocalDate fim, LocalDate lim)
            throws PrazoInvalidoException, DadoInvalidoException {
        verificarDuplicado(ano, num, s);
        String rotuloAntigo = s.getRotulo();
        s.editar(ano, num, ini, fim, lim);
        if (!rotuloAntigo.equals(s.getRotulo())) {
            PastaBiblioteca antiga = bibliotecaRaiz.abrirSubpasta(rotuloAntigo);
            if (antiga != null) {
                bibliotecaRaiz.renomearSubpasta(antiga, s.getRotulo());
            }
            for (Disciplina d : s.getDisciplinas()) {
                d.setPastaDisciplina(pastaDa(s, d));
            }
        }
    }

    private void verificarDuplicado(int ano, int num, Semestre ignorar) throws DadoInvalidoException {
        for (Semestre s : semestres) {
            if (s != ignorar && s.getAno() == ano && s.getNumeroSemestre() == num) {
                throw new DadoInvalidoException("Já existe o semestre " + s.getRotulo() + ".");
            }
        }
    }

    /** F3: remove o semestre, as disciplinas dele e a pasta da biblioteca. Sempre sobra um semestre ativo. */
    public void removerSemestre(Semestre s) throws ArquivoPdfInvalidoException {
        if (!semestres.remove(s)) {
            return;
        }
        // Se algum PDF não puder ser apagado, o semestre é removido mesmo assim e o aviso sai no final.
        ArquivoPdfInvalidoException aviso = null;
        PastaBiblioteca pasta = bibliotecaRaiz.abrirSubpasta(s.getRotulo());
        if (pasta != null) {
            try {
                bibliotecaRaiz.removerSubpasta(pasta);
            } catch (ArquivoPdfInvalidoException e) {
                aviso = e;
            }
        }
        if (semestreAtivo == s) {
            semestreAtivo = semestres.isEmpty() ? null : semestres.get(semestres.size() - 1);
        }
        if (semestres.isEmpty()) {
            criarSemestreInicialEmBranco();
        }
        if (aviso != null) {
            throw aviso;
        }
    }

    /** F4 */
    public void alternarSemestreAtivo(Semestre s) {
        if (!semestres.contains(s)) {
            throw new IllegalArgumentException("Semestre desconhecido.");
        }
        semestreAtivo = s;
    }

    /** F5: semestre "em branco" com valores padrão; o usuário completa depois pela F2. */
    public Semestre criarSemestreInicialEmBranco() {
        LocalDate hoje = LocalDate.now();
        int num = 1;
        while (existe(hoje.getYear(), num)) {
            num++;
        }
        try {
            Semestre s = new Semestre(hoje.getYear(), num, hoje, hoje.plusMonths(4), null);
            semestres.add(s);
            bibliotecaRaiz.criarSubpasta(s.getRotulo());
            semestreAtivo = s;
            return s;
        } catch (PrazoInvalidoException e) {
            throw new IllegalStateException("Valores padrão do semestre em branco inválidos", e);
        }
    }

    private boolean existe(int ano, int num) {
        return semestres.stream().anyMatch(s -> s.getAno() == ano && s.getNumeroSemestre() == num);
    }

    // =================================================================== disciplinas

    /** F6, criando também a pasta da disciplina na biblioteca. */
    public Disciplina cadastrarDisciplina(Semestre s, String cod, String nome, String prof, int cred)
            throws DadoInvalidoException {
        Disciplina d = s.cadastrarDisciplina(cod, nome, prof, cred);
        d.setPastaDisciplina(pastaDa(s, d));
        return d;
    }

    /** F7: edita a disciplina. Se o código mudar, a pasta dela na biblioteca é renomeada junto, com os PDFs. */
    public void editarDisciplina(Disciplina d, String cod, String nome, String prof, int cred)
            throws DadoInvalidoException {
        String codigoAntigo = d.getCodigo();
        d.editarDados(cod, nome, prof, cred);
        Semestre s = d.getSemestre();
        if (s != null && !codigoAntigo.equals(d.getCodigo())) {
            PastaBiblioteca pastaSemestre = bibliotecaRaiz.criarSubpasta(s.getRotulo());
            PastaBiblioteca antiga = pastaSemestre.abrirSubpasta(codigoAntigo);
            if (antiga != null) {
                pastaSemestre.renomearSubpasta(antiga, d.getCodigo());
            }
            d.setPastaDisciplina(pastaDa(s, d));
        }
    }

    /** F9: tranca a disciplina, se ainda estiver no prazo de trancamento do semestre. */
    public void trancarDisciplina(Disciplina d) throws PrazoInvalidoException {
        d.trancar(LocalDate.now());
    }

    public void destrancarDisciplina(Disciplina d) throws ConflitoDeHorarioException {
        d.destrancar();
    }

    /** F28: situação da disciplina usando as médias mínimas configuradas (F41). */
    public SituacaoDisciplina obterSituacao(Disciplina d) {
        return d.obterSituacaoAtual(configuracao.getMediaMinimaAprovacao(), configuracao.getMediaMinimaExame());
    }

    /** Média final da disciplina usando as médias mínimas configuradas (F41). */
    public double calcularMediaFinal(Disciplina d) throws FormulaInvalidaException {
        return d.calcularMediaFinal(configuracao.getMediaMinimaAprovacao(), configuracao.getMediaMinimaExame());
    }

    /** F8: remove a disciplina com tudo o que é dela, inclusive os PDFs. */
    public void removerDisciplina(Semestre s, Disciplina d) throws ArquivoPdfInvalidoException {
        s.removerDisciplina(d);
        // Se algum PDF não puder ser apagado, a disciplina é removida mesmo assim e o aviso sai no final.
        ArquivoPdfInvalidoException aviso = null;
        PastaBiblioteca pasta = d.getPastaDisciplina();
        if (pasta != null && pasta.getPastaPai() != null) {
            try {
                pasta.getPastaPai().removerSubpasta(pasta);
            } catch (ArquivoPdfInvalidoException e) {
                aviso = e;
            }
        }
        if (aviso != null) {
            throw aviso;
        }
    }

    private PastaBiblioteca pastaDa(Semestre s, Disciplina d) {
        return bibliotecaRaiz.criarSubpasta(s.getRotulo()).criarSubpasta(d.getCodigo());
    }

    // =================================================================== atividades

    /** Todas as atividades do semestre ativo, já ordenadas (F19 a F21). O status de cada uma é calculado na hora. */
    public List<Atividade> listarAtividadesSemestreAtivo(boolean incluirTrancadas) {
        List<Atividade> lista = new ArrayList<>();
        if (semestreAtivo == null) {
            return lista;
        }
        for (Disciplina d : semestreAtivo.getDisciplinas()) {
            if (d.isTrancada() && !incluirTrancadas) {
                continue;
            }
            lista.addAll(d.getAtividades());
        }
        return ordenadorAtividades.ordenar(lista);
    }

    /** F22: filtros opcionais (null = não filtra). A busca procura no título, sem diferenciar maiúsculas. */
    public List<Atividade> filtrarAtividades(Disciplina disc, Class<? extends Atividade> tipo, StatusAtividade st,
                                             String busca, boolean incluirTrancadas) {
        String termo = busca == null ? "" : busca.trim().toLowerCase(Locale.ROOT);
        LocalDate hoje = LocalDate.now();
        List<Atividade> resultado = new ArrayList<>();
        for (Atividade a : listarAtividadesSemestreAtivo(incluirTrancadas)) {
            if (disc != null && a.getDisciplina() != disc) {
                continue;
            }
            if (tipo != null && !tipo.isInstance(a)) {
                continue;
            }
            if (st != null && a.getStatus(hoje) != st) {
                continue;
            }
            if (!termo.isEmpty() && !a.getTitulo().toLowerCase(Locale.ROOT).contains(termo)) {
                continue;
            }
            resultado.add(a);
        }
        return resultado;
    }

    public void setOrdenadorAtividades(EstrategiaOrdenacaoAtividade est) {
        if (est == null) {
            throw new IllegalArgumentException("A estratégia de ordenação não pode ser nula.");
        }
        this.ordenadorAtividades = est;
    }

    public EstrategiaOrdenacaoAtividade getOrdenadorAtividades() {
        return ordenadorAtividades;
    }

    // =================================================================== notificações

    /**
     * F42 e F43: notificações não dispensadas do semestre ativo, geradas na hora a partir dos dados
     * (então refletem qualquer mudança, sem precisar "atualizar"). Ordem: por urgência (mais urgente
     * primeiro) ou por data (mais antiga primeiro).
     */
    public List<Notificacao> listarNotificacoes(boolean porUrgencia) {
        return listarNotificacoes(porUrgencia, LocalDate.now(), LocalTime.now());
    }

    /** Igual ao anterior, numa data e hora escolhidas (útil para testes). */
    public List<Notificacao> listarNotificacoes(boolean porUrgencia, LocalDate hoje, LocalTime agora) {
        Map<String, Notificacao> unicas = new LinkedHashMap<>();
        if (semestreAtivo != null) {
            for (Disciplina d : semestreAtivo.getDisciplinas()) {
                for (Notificacao n : d.gerarNotificacoes(hoje, agora, configuracao.getDiasAntecedenciaAviso(),
                        configuracao.getMediaMinimaExame())) {
                    if (!chavesNotificacoesLidas.contains(n.getChaveUnica())) {
                        unicas.putIfAbsent(n.getChaveUnica(), n);
                    }
                }
            }
        }
        List<Notificacao> lista = new ArrayList<>(unicas.values());
        if (porUrgencia) {
            Collections.sort(lista);
        } else {
            lista.sort(Comparator.comparing(Notificacao::getDataReferencia).thenComparing(Comparator.naturalOrder()));
        }
        return lista;
    }

    public int contarNotificacoesNaoLidas() {
        return listarNotificacoes(true).size();
    }

    /** F44: dispensa a notificação e grava, para ela não voltar a aparecer. */
    public void dispensarNotificacao(Notificacao n) throws ArquivoCorrompidoException {
        chavesNotificacoesLidas.add(n.getChaveUnica());
        salvarDados();
    }

    /** F45: dispensa todas as notificações que estão aparecendo agora. */
    public void limparTodasNotificacoes() throws ArquivoCorrompidoException {
        for (Notificacao n : listarNotificacoes(true)) {
            chavesNotificacoesLidas.add(n.getChaveUnica());
        }
        salvarDados();
    }

    // =================================================================== acesso

    public List<Semestre> getSemestres() {
        return Collections.unmodifiableList(semestres);
    }

    public Semestre getSemestreAtivo() {
        return semestreAtivo;
    }

    public Configuracao getConfiguracao() {
        return configuracao;
    }

    public PastaBiblioteca getBibliotecaRaiz() {
        return bibliotecaRaiz;
    }

    public PersistenciaCSV getPersistencia() {
        return persistencia;
    }

    /** true se carregarDados leu os arquivos (mesmo que tenha pulado algumas linhas com problema). */
    public boolean isDadosCarregados() {
        return dadosCarregados;
    }
}
