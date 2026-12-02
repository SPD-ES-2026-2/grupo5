package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Resumo calculado de uma obra (não persistido). Produzido por {@code CalculadoraResumoObra}.
 *
 * @param obraId                   obra resumida
 * @param percentualGeral          média simples do percentual das etapas ativas (0 se não houver)
 * @param etapasPorStatus          quantidade de etapas ativas por status (todos os status presentes)
 * @param diasDeImpacto            soma dos dias de impacto das ocorrências ativas
 * @param dataPrevistaAjustada     data prevista de fim somada aos dias de impacto
 * @param custoMateriais           soma do custo total dos consumos ativos (escala 2)
 * @param funcionariosAlocadosHoje funcionários distintos com alocação vigente na data
 * @param situacaoAlvara           situação do alvará na data, ou {@code SEM_ALVARA}
 */
public record ResumoObraDTO(String obraId, int percentualGeral, Map<StatusEtapa, Integer> etapasPorStatus,
                            int diasDeImpacto, LocalDate dataPrevistaAjustada, BigDecimal custoMateriais,
                            int funcionariosAlocadosHoje, SituacaoAlvara situacaoAlvara) {

    /**
     * Garante um mapa imutável de contagens.
     *
     * @param obraId                   obra resumida
     * @param percentualGeral          percentual geral
     * @param etapasPorStatus          contagem por status
     * @param diasDeImpacto            dias de impacto
     * @param dataPrevistaAjustada     data ajustada
     * @param custoMateriais           custo de materiais
     * @param funcionariosAlocadosHoje funcionários alocados
     * @param situacaoAlvara           situação do alvará
     */
    public ResumoObraDTO {
        etapasPorStatus = etapasPorStatus == null ? Map.of() : Map.copyOf(etapasPorStatus);
    }
}
