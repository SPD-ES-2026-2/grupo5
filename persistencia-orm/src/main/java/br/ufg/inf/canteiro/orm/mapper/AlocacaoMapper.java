package br.ufg.inf.canteiro.orm.mapper;

import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.orm.modelo.Alocacao;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;
import br.ufg.inf.canteiro.orm.modelo.Obra;

/**
 * Converte {@link Alocacao} ↔ {@link AlocacaoDTO}.
 */
public final class AlocacaoMapper {

    private AlocacaoMapper() {
    }

    /**
     * Converte a entidade em DTO.
     *
     * @param e entidade
     * @return DTO com os mesmos valores ({@code funcionarioId} e {@code obraId} = ids das referências)
     */
    public static AlocacaoDTO paraDTO(Alocacao e) {
        return new AlocacaoDTO(e.getId(), e.getCriadoEm(), e.getAtualizadoEm(), e.isExcluido(),
                e.getFuncionarioId(), e.getObraId(), e.getFuncaoNaObra(), e.getDataInicio(), e.getDataFim());
    }

    /**
     * Converte o DTO em entidade; funcionário e obra são referências só com o id.
     *
     * @param d DTO
     * @return entidade com os mesmos valores
     */
    public static Alocacao paraEntidade(AlocacaoDTO d) {
        Alocacao e = new Alocacao();
        e.setId(d.id());
        e.setCriadoEm(d.criadoEm());
        e.setAtualizadoEm(d.atualizadoEm());
        e.setExcluido(d.excluido());
        e.setFuncionario(Funcionario.referencia(d.funcionarioId()));
        e.setObra(Obra.referencia(d.obraId()));
        e.setFuncaoNaObra(d.funcaoNaObra());
        e.setDataInicio(d.dataInicio());
        e.setDataFim(d.dataFim());
        return e;
    }
}
