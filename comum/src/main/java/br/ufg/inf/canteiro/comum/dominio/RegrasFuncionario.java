package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

/**
 * Regras da entidade Funcionário.
 */
public final class RegrasFuncionario {

    private RegrasFuncionario() {
    }

    /**
     * Valida os campos do funcionário, acumulando todos os erros. CPF e telefone devem vir sem máscara.
     *
     * @param funcionario funcionário a validar
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(FuncionarioDTO funcionario) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, funcionario.id());
        erros.texto("nome", funcionario.nome(), 3, 120);
        if (erros.obrigatorio("cpf", funcionario.cpf())) {
            if (!funcionario.cpf().matches("\\d{11}")) {
                erros.erro("cpf", "deve ter 11 dígitos, sem pontos nem traço");
            } else if (!ValidadorCpf.valido(funcionario.cpf())) {
                erros.erro("cpf", "CPF inválido");
            }
        }
        erros.obrigatorio("funcao", funcionario.funcao());
        String telefone = funcionario.telefone();
        erros.se(telefone != null && !telefone.isEmpty() && !telefone.matches("\\d{10,11}"), "telefone",
                "deve ter 10 ou 11 dígitos, sem máscara");
        erros.lancarSeHouverErros();
    }
}
