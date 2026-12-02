package br.ufg.inf.canteiro.comum.dominio;

/**
 * Valida CPFs pelos dígitos verificadores (módulo 11).
 */
public final class ValidadorCpf {

    private ValidadorCpf() {
    }

    /**
     * Remove a máscara de um CPF, mantendo só os dígitos.
     *
     * @param cpf CPF com ou sem máscara (pode ser nulo)
     * @return somente os dígitos, ou {@code null} se a entrada for nula
     */
    public static String normalizar(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    /**
     * Indica se o CPF é válido. Aceita só dígitos ({@code 52998224725}) ou a máscara completa
     * ({@code 529.982.247-25}); rejeita CPFs com todos os dígitos iguais.
     *
     * @param cpf CPF a verificar (pode ser nulo)
     * @return {@code true} se os dígitos verificadores conferirem
     */
    public static boolean valido(String cpf) {
        if (cpf == null) {
            return false;
        }
        String digitos;
        if (cpf.matches("\\d{11}")) {
            digitos = cpf;
        } else if (cpf.matches("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}")) {
            digitos = normalizar(cpf);
        } else {
            return false;
        }
        if (digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    private static int digitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
