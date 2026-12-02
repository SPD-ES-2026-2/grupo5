package br.ufg.inf.canteiro.desktop.model;

import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;

/**
 * Dados de um card do painel: a obra e o seu resumo calculado.
 *
 * @param obra   obra
 * @param resumo resumo calculado por {@code CalculadoraResumoObra}
 */
public record CartaoObra(ObraDTO obra, ResumoObraDTO resumo) {
}
