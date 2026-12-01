package br.unicamp.ic.mc322.model;

/**
 * Situação do aluno na disciplina (F31).
 * EM_ANDAMENTO: nenhuma avaliação cadastrada ainda, ou há avaliações sem nota e a aprovação continua possível.
 * FORMULA_INVALIDA: a fórmula personalizada não pôde ser calculada (por exemplo, divisão por zero).
 */
public enum SituacaoDisciplina {
    EM_ANDAMENTO("Em andamento"),
    APROVADO("Aprovado"),
    EM_EXAME("Em exame"),
    REPROVADO("Reprovado"),
    REPROVADO_POR_FALTA("Reprovado por falta"),
    REPROVACAO_INEVITAVEL("Reprovação inevitável"),
    TRANCADA("Trancada"),
    FORMULA_INVALIDA("Fórmula inválida");

    private final String nome;

    SituacaoDisciplina(String nome) {
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
