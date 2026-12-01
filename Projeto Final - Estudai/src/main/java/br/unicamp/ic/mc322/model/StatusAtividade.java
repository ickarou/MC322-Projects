package br.unicamp.ic.mc322.model;

/** Status de uma atividade (F14, F20). Só CONCLUIDA é uma escolha do usuário; os outros são calculados. */
public enum StatusAtividade {
    PENDENTE("Pendente"), EM_ANDAMENTO("Em andamento"), CONCLUIDA("Concluída"), ATRASADA("Atrasada");

    private final String nome;

    StatusAtividade(String nome) {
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
