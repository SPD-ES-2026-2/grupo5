package br.ufg.inf.canteiro.comum.erro;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Um ou mais campos têm valores inválidos. Carrega todos os erros encontrados, não só o primeiro.
 */
public class ValidacaoException extends RuntimeException {

    private final Map<String, String> erros;

    /**
     * Cria a exceção com os erros por campo.
     *
     * @param erros mapa {@code campo → mensagem}, na ordem em que foram encontrados; não pode ser vazio
     */
    public ValidacaoException(Map<String, String> erros) {
        super(montarMensagem(erros));
        this.erros = Collections.unmodifiableMap(new LinkedHashMap<>(erros));
    }

    /**
     * Cria a exceção com um único erro de campo.
     *
     * @param campo    nome do campo (igual ao nome do componente no DTO)
     * @param mensagem mensagem para o usuário
     */
    public ValidacaoException(String campo, String mensagem) {
        this(Map.of(campo, mensagem));
    }

    /**
     * Devolve os erros por campo.
     *
     * @return mapa imutável {@code campo → mensagem}
     */
    public Map<String, String> getErros() {
        return erros;
    }

    private static String montarMensagem(Map<String, String> erros) {
        if (erros == null || erros.isEmpty()) {
            throw new IllegalArgumentException("ValidacaoException exige ao menos um erro");
        }
        return "Dados inválidos: " + erros.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("; "));
    }
}
