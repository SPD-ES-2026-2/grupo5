package br.ufg.inf.canteiro.comum.erro;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Acumula erros de campo durante uma validação e, no fim, lança uma única {@link ValidacaoException}
 * com todos eles. Mantém só o primeiro erro de cada campo.
 */
public final class ColetorErros {

    private final Map<String, String> erros = new LinkedHashMap<>();

    /**
     * Registra um erro no campo, se ainda não houver erro para ele.
     *
     * @param campo    nome do campo
     * @param mensagem mensagem para o usuário
     * @return este coletor, para encadear chamadas
     */
    public ColetorErros erro(String campo, String mensagem) {
        erros.putIfAbsent(campo, mensagem);
        return this;
    }

    /**
     * Registra o erro se a condição for verdadeira.
     *
     * @param condicao {@code true} quando o valor é inválido
     * @param campo    nome do campo
     * @param mensagem mensagem para o usuário
     * @return este coletor
     */
    public ColetorErros se(boolean condicao, String campo, String mensagem) {
        if (condicao) {
            erro(campo, mensagem);
        }
        return this;
    }

    /**
     * Exige que o valor não seja nulo.
     *
     * @param campo nome do campo
     * @param valor valor a verificar
     * @return {@code true} se o valor estiver presente
     */
    public boolean obrigatorio(String campo, Object valor) {
        if (valor == null) {
            erro(campo, "é obrigatório");
            return false;
        }
        return true;
    }

    /**
     * Exige texto preenchido, sem espaços nas pontas e com tamanho entre {@code min} e {@code max}.
     *
     * @param campo nome do campo
     * @param valor texto a verificar
     * @param min   tamanho mínimo (inclusive)
     * @param max   tamanho máximo (inclusive)
     * @return {@code true} se o texto for válido
     */
    public boolean texto(String campo, String valor, int min, int max) {
        if (valor == null || valor.isBlank()) {
            erro(campo, "é obrigatório");
            return false;
        }
        return textoOpcional(campo, valor, min, max);
    }

    /**
     * Valida um texto opcional: nulo ou vazio é aceito; se presente, segue as regras de {@link #texto}.
     *
     * @param campo nome do campo
     * @param valor texto a verificar
     * @param min   tamanho mínimo (inclusive)
     * @param max   tamanho máximo (inclusive)
     * @return {@code true} se o texto for válido ou ausente
     */
    public boolean textoOpcional(String campo, String valor, int min, int max) {
        if (valor == null || valor.isEmpty()) {
            return true;
        }
        if (!valor.equals(valor.strip())) {
            erro(campo, "não pode começar nem terminar com espaço");
            return false;
        }
        if (valor.length() < min || valor.length() > max) {
            erro(campo, min == max
                    ? "deve ter " + min + " caracteres"
                    : "deve ter entre " + min + " e " + max + " caracteres");
            return false;
        }
        return true;
    }

    /**
     * Exige um decimal presente, maior ou igual a zero (ou estritamente positivo) e com no máximo {@code escala}
     * casas decimais.
     *
     * @param campo        nome do campo
     * @param valor        valor a verificar
     * @param escalaMaxima número máximo de casas decimais
     * @param positivo     {@code true} para exigir valor maior que zero; {@code false} para aceitar zero
     * @return {@code true} se o valor for válido
     */
    public boolean decimal(String campo, BigDecimal valor, int escalaMaxima, boolean positivo) {
        if (!obrigatorio(campo, valor)) {
            return false;
        }
        if (positivo ? valor.signum() <= 0 : valor.signum() < 0) {
            erro(campo, positivo ? "deve ser maior que zero" : "não pode ser negativo");
            return false;
        }
        if (valor.stripTrailingZeros().scale() > escalaMaxima) {
            erro(campo, "deve ter no máximo " + escalaMaxima + " casas decimais");
            return false;
        }
        return true;
    }

    /**
     * Indica se algum erro foi registrado.
     *
     * @return {@code true} se houver erros
     */
    public boolean temErros() {
        return !erros.isEmpty();
    }

    /**
     * Lança {@link ValidacaoException} com todos os erros acumulados, se houver algum.
     *
     * @throws ValidacaoException se algum erro foi registrado
     */
    public void lancarSeHouverErros() {
        if (!erros.isEmpty()) {
            throw new ValidacaoException(erros);
        }
    }
}
