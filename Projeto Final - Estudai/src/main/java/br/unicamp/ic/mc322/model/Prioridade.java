package br.unicamp.ic.mc322.model;

/** Prioridade de uma atividade. O peso é usado na ordenação por prioridade. */
public enum Prioridade {
    BAIXA(1, "Baixa"), MEDIA(2, "Média"), ALTA(3, "Alta");

    private final int peso;
    private final String nome;

    Prioridade(int peso, String nome) {
        this.peso = peso;
        this.nome = nome;
    }

    public int getPeso() {
        return peso;
    }

    public String getNome() {
        return nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
