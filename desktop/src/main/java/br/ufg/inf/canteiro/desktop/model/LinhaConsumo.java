package br.ufg.inf.canteiro.desktop.model;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;

import java.math.BigDecimal;

/**
 * Consumo de material acompanhado do nome e da unidade do material e do custo total calculado.
 *
 * @param consumo      consumo
 * @param nomeMaterial nome do material
 * @param unidade      unidade do material
 * @param custoTotal   quantidade × custo unitário na data (escala 2)
 */
public record LinhaConsumo(ConsumoDTO consumo, String nomeMaterial, Unidade unidade, BigDecimal custoTotal) {
}
