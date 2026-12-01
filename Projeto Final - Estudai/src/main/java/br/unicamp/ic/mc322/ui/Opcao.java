package br.unicamp.ic.mc322.ui;

/**
 * Uma opção de uma lista de seleção (ComboBox): o texto que aparece e o valor que ele representa.
 * O valor pode ser null, para opções como "Todas as disciplinas" (sem filtro).
 */
public record Opcao<T>(String rotulo, T valor) {

    @Override
    public String toString() {
        return rotulo;
    }
}
