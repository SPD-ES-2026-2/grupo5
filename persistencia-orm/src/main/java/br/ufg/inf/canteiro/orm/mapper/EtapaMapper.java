package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Obra;

/**
 * Converte {@link Etapa} ↔ {@link EtapaDTO}.
 */
public final class EtapaMapper {

    private EtapaMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores ({@code obraId} = id da obra referenciada)
     */
    public static EtapaDTO paraDTO(Etapa e) {
        return new EtapaDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(), e.getObraId(),
                e.getNome(), e.getOrdem(), e.getDataInicioPrevista(), e.getDataFimPrevista(),
                e.getPercentualConcluido(), e.getStatus());
    }

    /**
     * Converte o DTO em entidade; a obra é uma referência só com o id.
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Etapa paraEntidade(EtapaDTO d) {
        Etapa e = new Etapa();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setObra(Obra.referencia(d.obraId()));
        e.setNome(d.nome());
        e.setOrdem(d.ordem());
        e.setDataInicioPrevista(d.dataInicioPrevista());
        e.setDataFimPrevista(d.dataFimPrevista());
        e.setPercentualConcluido(d.percentualConcluido());
        e.setStatus(d.status());
        return e;
    }
}
