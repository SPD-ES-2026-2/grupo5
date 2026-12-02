package br.ufg.inf.canteiro.desktop.model;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;

/**
 * Linha da lista de obras: a obra, o percentual geral das etapas e a situação do alvará.
 *
 * @param obra            obra
 * @param percentualGeral média do percentual concluído das etapas (0 a 100)
 * @param situacaoAlvara  situação do alvará na data de hoje
 */
public record LinhaObra(ObraDTO obra, int percentualGeral, SituacaoAlvara situacaoAlvara) {
}
