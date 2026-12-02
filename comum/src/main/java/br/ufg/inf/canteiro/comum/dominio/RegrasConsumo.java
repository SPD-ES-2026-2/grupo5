package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.erro.ColetorErros;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Regras da entidade associativa Consumo (Material N:M Etapa).
 */
public final class RegrasConsumo {

    private RegrasConsumo() {
    }

    /**
     * Valida os campos do consumo, acumulando todos os erros.
     *
     * @param consumo consumo a validar
     * @param hoje    data de referência para "não futura"
     * @throws ValidacaoException se algum campo for inválido
     */
    public static void validar(ConsumoDTO consumo, LocalDate hoje) {
        ColetorErros erros = new ColetorErros();
        RegrasComuns.idOpcional(erros, consumo.id());
        RegrasComuns.referencia(erros, "materialId", consumo.materialId());
        RegrasComuns.referencia(erros, "etapaId", consumo.etapaId());
        if (erros.obrigatorio("data", consumo.data())) {
            erros.se(consumo.data().isAfter(hoje), "data", "não pode estar no futuro");
        }
        erros.decimal("quantidade", consumo.quantidade(), 3, true);
        erros.decimal("custoUnitarioNaData", consumo.custoUnitarioNaData(), 2, false);
        erros.lancarSeHouverErros();
    }

    /**
     * Calcula o custo total: quantidade × custo unitário, arredondado HALF_EVEN com 2 casas.
     *
     * @param quantidade    quantidade consumida
     * @param custoUnitario custo por unidade
     * @return custo total com escala 2
     */
    public static BigDecimal custoTotal(BigDecimal quantidade, BigDecimal custoUnitario) {
        return quantidade.multiply(custoUnitario).setScale(2, RoundingMode.HALF_EVEN);
    }

    /**
     * Calcula o custo total de um consumo.
     *
     * @param consumo consumo
     * @return custo total com escala 2
     */
    public static BigDecimal custoTotal(ConsumoDTO consumo) {
        return custoTotal(consumo.quantidade(), consumo.custoUnitarioNaData());
    }
}
