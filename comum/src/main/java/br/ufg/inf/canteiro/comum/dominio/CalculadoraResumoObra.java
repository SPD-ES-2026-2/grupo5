package br.ufg.inf.canteiro.comum.dominio;

import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcula o {@link ResumoObraDTO} de uma obra. Função pura: o mesmo código serve ao desktop e à API.
 *
 * <p>Registros excluídos são ignorados, assim como ocorrências e consumos de etapas excluídas ou de outras obras.</p>
 */
public final class CalculadoraResumoObra {

    private CalculadoraResumoObra() {
    }

    /**
     * Calcula o resumo da obra.
     *
     * @param obra        obra a resumir
     * @param alvara      alvará da obra (pode ser nulo)
     * @param etapas      etapas da obra
     * @param ocorrencias ocorrências das etapas da obra
     * @param consumos    consumos das etapas da obra
     * @param alocacoes   alocações da obra
     * @param hoje        data de referência (alvará e alocações vigentes)
     * @return resumo calculado
     */
    public static ResumoObraDTO calcular(ObraDTO obra, AlvaraDTO alvara, List<EtapaDTO> etapas,
                                         List<OcorrenciaDTO> ocorrencias, List<ConsumoDTO> consumos,
                                         List<AlocacaoDTO> alocacoes, LocalDate hoje) {
        List<EtapaDTO> etapasAtivas = etapas.stream()
                .filter(e -> !e.excluido() && obra.id().equals(e.obraId()))
                .toList();
        Set<String> idsEtapas = etapasAtivas.stream().map(EtapaDTO::id).collect(Collectors.toSet());

        int percentualGeral = etapasAtivas.isEmpty() ? 0 : BigDecimal
                .valueOf(etapasAtivas.stream().mapToInt(EtapaDTO::percentualConcluido).sum())
                .divide(BigDecimal.valueOf(etapasAtivas.size()), 0, RoundingMode.HALF_UP)
                .intValue();

        Map<StatusEtapa, Integer> porStatus = new EnumMap<>(StatusEtapa.class);
        for (StatusEtapa status : StatusEtapa.values()) {
            porStatus.put(status, 0);
        }
        etapasAtivas.forEach(e -> porStatus.merge(RegrasEtapa.statusPara(e.percentualConcluido()), 1, Integer::sum));

        int diasDeImpacto = ocorrencias.stream()
                .filter(o -> !o.excluido() && idsEtapas.contains(o.etapaId()))
                .mapToInt(OcorrenciaDTO::impactoDias)
                .sum();

        BigDecimal custo = consumos.stream()
                .filter(c -> !c.excluido() && idsEtapas.contains(c.etapaId()))
                .map(RegrasConsumo::custoTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_EVEN);

        int alocadosHoje = (int) alocacoes.stream()
                .filter(a -> obra.id().equals(a.obraId()) && RegrasAlocacao.vigenteEm(a, hoje))
                .map(AlocacaoDTO::funcionarioId)
                .distinct()
                .count();

        AlvaraDTO alvaraDaObra = alvara != null && obra.id().equals(alvara.obraId()) ? alvara : null;

        return new ResumoObraDTO(obra.id(), percentualGeral, porStatus, diasDeImpacto,
                obra.dataPrevistaFim().plusDays(diasDeImpacto), custo, alocadosHoje,
                RegrasAlvara.situacao(alvaraDaObra, hoje));
    }
}
