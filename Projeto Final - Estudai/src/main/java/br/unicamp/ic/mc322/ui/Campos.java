package br.unicamp.ic.mc322.ui;

import br.unicamp.ic.mc322.exceptions.DadoInvalidoException;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Leitura e formatação dos campos dos formulários. Converte o texto digitado em números, datas e horas,
 * e transforma erros de digitação em DadoInvalidoException com uma mensagem clara (F42),
 * em vez das exceções técnicas do Java.
 */
public final class Campos {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Na leitura, aceita também dia e mês com um dígito (1/9/2026). */
    private static final DateTimeFormatter DATA_DIGITADA = DateTimeFormatter.ofPattern("d/M/yyyy");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("H:mm");

    private Campos() {
    }

    // ------------------------------------------------------------------ criar controles

    public static TextField texto(String inicial) {
        TextField campo = new TextField(inicial == null ? "" : inicial);
        campo.setPrefColumnCount(20);
        return campo;
    }

    public static TextField numero(String inicial) {
        TextField campo = new TextField(inicial);
        campo.setPrefColumnCount(6);
        return campo;
    }

    /**
     * Campo de data com calendário. O formato é sempre dia/mês/ano, mesmo que o Windows esteja em
     * outro idioma (por padrão, o JavaFX usaria o formato do idioma do sistema).
     */
    public static DatePicker data(LocalDate inicial) {
        DatePicker campo = new DatePicker(inicial);
        campo.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate data) {
                return data == null ? "" : data.format(DATA);
            }

            @Override
            public LocalDate fromString(String texto) {
                return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.trim(), DATA_DIGITADA);
            }
        });
        campo.setPromptText("dd/mm/aaaa");
        return campo;
    }

    // ------------------------------------------------------------------ ler valores

    public static int inteiro(TextField campo, String nome) throws DadoInvalidoException {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new DadoInvalidoException("O campo \"" + nome + "\" precisa ser um número inteiro.");
        }
    }

    /** Aceita vírgula ou ponto como separador decimal (ex.: 7,5 ou 7.5). */
    public static double decimal(TextField campo, String nome) throws DadoInvalidoException {
        double valor;
        try {
            valor = Double.parseDouble(campo.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            valor = Double.NaN;
        }
        // Double.parseDouble também aceita "NaN" e "Infinity", que não são números para o usuário.
        if (!Double.isFinite(valor)) {
            throw new DadoInvalidoException("O campo \"" + nome + "\" precisa ser um número (ex.: 7,5).");
        }
        return valor;
    }

    /**
     * Lê a data do campo. Usa o texto digitado, e não só o valor escolhido no calendário: no JavaFX, uma
     * data digitada só vira o valor do campo quando ele perde o foco, e o usuário pode clicar em OK antes.
     */
    public static LocalDate data(DatePicker campo, String nome, boolean obrigatoria) throws DadoInvalidoException {
        String texto = campo.getEditor().getText().trim();
        if (texto.isEmpty()) {
            if (obrigatoria) {
                throw new DadoInvalidoException("Informe a data em \"" + nome + "\".");
            }
            return null;
        }
        try {
            return campo.getConverter().fromString(texto);
        } catch (DateTimeParseException e) {
            throw new DadoInvalidoException("Data inválida em \"" + nome + "\": use o formato dd/mm/aaaa.");
        }
    }

    /** Aceita "10:00", "9:30" ou só "10". */
    public static LocalTime hora(TextField campo, String nome) throws DadoInvalidoException {
        String texto = campo.getText().trim();
        if (!texto.isEmpty() && !texto.contains(":")) {
            texto = texto + ":00";
        }
        try {
            return LocalTime.parse(texto, HORA);
        } catch (DateTimeParseException e) {
            throw new DadoInvalidoException("Hora inválida em \"" + nome + "\": use o formato 10:00.");
        }
    }

    // ------------------------------------------------------------------ formatar para mostrar

    public static String formatar(LocalDate data) {
        return data == null ? "—" : data.format(DATA);
    }

    public static String formatarDiaMes(LocalDate data) {
        return data == null ? "—" : data.format(DIA_MES);
    }

    public static String formatar(LocalTime hora) {
        return hora == null ? "" : hora.format(HORA);
    }

    /** Número com duas casas decimais, no formato brasileiro (6,50). */
    public static String formatar(double numero) {
        return String.format("%.2f", numero);
    }
}
