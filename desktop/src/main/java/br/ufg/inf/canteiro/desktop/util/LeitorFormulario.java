package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Lê os campos de um formulário convertendo o texto digitado (datas, números, horas) e acumula os erros de
 * conversão por nome de campo, no mesmo formato da {@link ValidacaoException} do domínio. Assim um "abc" no
 * campo de custo é destacado na tela do mesmo jeito que um custo negativo recusado pelas regras.
 *
 * <p>Os nomes de campo devem ser os nomes dos componentes do DTO correspondente.</p>
 */
public class LeitorFormulario {

    private final ColetorErros erros = new ColetorErros();

    /**
     * Lê a data de um {@link DatePicker}, considerando o texto ainda não confirmado no editor.
     *
     * @param campo  nome do campo no DTO
     * @param seletor seletor de data
     * @return a data, ou {@code null} se vazia ou inválida (o erro é registrado)
     */
    public LocalDate data(String campo, DatePicker seletor) {
        String texto = seletor.getEditor() == null ? null : seletor.getEditor().getText();
        if (texto == null || texto.isBlank()) {
            return seletor.isEditable() ? null : seletor.getValue();
        }
        try {
            LocalDate data = Formatadores.lerData(texto);
            seletor.setValue(data);
            return data;
        } catch (IllegalArgumentException e) {
            erros.erro(campo, e.getMessage());
            return null;
        }
    }

    /**
     * Lê um número decimal no padrão brasileiro.
     *
     * @param campo nome do campo no DTO
     * @param texto campo de texto
     * @return o número, ou {@code null} se vazio ou inválido (o erro é registrado)
     */
    public BigDecimal decimal(String campo, TextInputControl texto) {
        try {
            return Formatadores.lerDecimal(texto.getText());
        } catch (IllegalArgumentException e) {
            erros.erro(campo, e.getMessage());
            return null;
        }
    }

    /**
     * Lê um número inteiro.
     *
     * @param campo  nome do campo no DTO
     * @param texto  campo de texto
     * @param padrao valor usado quando o campo estiver vazio
     * @return o número lido, ou o padrão se vazio ou inválido (o erro é registrado)
     */
    public int inteiro(String campo, TextInputControl texto, int padrao) {
        try {
            Integer valor = Formatadores.lerInteiro(texto.getText());
            return valor == null ? padrao : valor;
        } catch (IllegalArgumentException e) {
            erros.erro(campo, e.getMessage());
            return padrao;
        }
    }

    /**
     * Lê uma hora {@code HH:mm}.
     *
     * @param campo nome do campo no DTO
     * @param texto campo de texto
     * @return a hora, ou {@code null} se vazia ou inválida (o erro é registrado)
     */
    public LocalTime hora(String campo, TextInputControl texto) {
        try {
            return Formatadores.lerHora(texto.getText());
        } catch (IllegalArgumentException e) {
            erros.erro(campo, e.getMessage());
            return null;
        }
    }

    /**
     * Registra um erro de preenchimento.
     *
     * @param campo    nome do campo
     * @param mensagem mensagem para o usuário
     */
    public void erro(String campo, String mensagem) {
        erros.erro(campo, mensagem);
    }

    /**
     * Lança {@link ValidacaoException} com todos os erros de conversão acumulados, se houver algum.
     *
     * @throws ValidacaoException se algum campo não pôde ser lido
     */
    public void lancarSeHouverErros() {
        erros.lancarSeHouverErros();
    }
}
