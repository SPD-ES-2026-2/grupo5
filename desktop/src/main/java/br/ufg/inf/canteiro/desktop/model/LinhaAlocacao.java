package br.ufg.inf.canteiro.desktop.model;

import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;

/**
 * Alocação acompanhada dos nomes do funcionário e da obra, para exibição.
 *
 * @param alocacao        alocação
 * @param nomeFuncionario nome do funcionário alocado
 * @param nomeObra        nome da obra
 * @param vigente         {@code true} se a alocação vale na data de hoje
 */
public record LinhaAlocacao(AlocacaoDTO alocacao, String nomeFuncionario, String nomeObra, boolean vigente) {
}
