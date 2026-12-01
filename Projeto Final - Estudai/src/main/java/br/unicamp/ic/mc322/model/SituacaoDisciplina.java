package br.unicamp.ic.mc322.model;

/**
 * Situação do aluno na disciplina (F31).
 * EM_ANDAMENTO: nenhuma avaliação cadastrada ainda, ou há avaliações sem nota e a aprovação continua possível.
 * FORMULA_INVALIDA: a fórmula personalizada não pôde ser calculada (por exemplo, divisão por zero).
 */
public enum SituacaoDisciplina {
    EM_ANDAMENTO, APROVADO, EM_EXAME, REPROVADO, REPROVADO_POR_FALTA, REPROVACAO_INEVITAVEL, TRANCADA,
    FORMULA_INVALIDA
}
