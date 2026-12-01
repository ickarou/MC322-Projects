package br.unicamp.ic.mc322.model;

/** F35. OK: abaixo de 75% do limite; ATENCAO: 75% ou mais; REPROVADO_POR_FALTA: limite ultrapassado. */
public enum StatusFaltas {
    OK("OK"), ATENCAO("Atenção"), REPROVADO_POR_FALTA("Reprovado por falta");

    private final String nome;

    StatusFaltas(String nome) {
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
