package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasOcorrencia;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.OcorrenciaMapper;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Ocorrencia;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.util.List;

/**
 * Repositório de ocorrências (lado "N" de Etapa 1:N Ocorrência).
 *
 * <p>Antes de gravar: valida com {@link RegrasOcorrencia#validar} (data/hora não futura segundo o relógio do
 * banco, acidente com gravidade média ou alta) e exige a etapa existente e não excluída.</p>
 */
public class RepositorioOcorrencia extends RepositorioBase<Ocorrencia, OcorrenciaDTO> {

    RepositorioOcorrencia(Repositorios repositorios) {
        super(repositorios, Ocorrencia.class, OcorrenciaDTO.class, NomesEntidade.OCORRENCIA,
                OcorrenciaMapper::paraDTO, OcorrenciaMapper::paraEntidade);
    }

    /**
     * Lista as ocorrências não excluídas da etapa, da mais recente para a mais antiga.
     *
     * @param etapaId id da etapa
     * @return ocorrências da etapa
     */
    public List<OcorrenciaDTO> listarPorEtapa(String etapaId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Ocorrencia.COLUNA_ETAPA, arg(etapaId));
            ordenar(qb);
        });
    }

    /**
     * Lista as ocorrências não excluídas de todas as etapas não excluídas da obra (junção com {@code etapa}),
     * da mais recente para a mais antiga.
     *
     * @param obraId id da obra
     * @return ocorrências da obra
     */
    public List<OcorrenciaDTO> listarPorObra(String obraId) {
        return consultar(qb -> {
            QueryBuilder<Etapa, String> etapas = banco.dao(Etapa.class).queryBuilder();
            etapas.where().eq(Etapa.COLUNA_OBRA, arg(obraId)).and().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false);
            qb.join(etapas);
            ordenar(qb);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Ocorrencia, String> qb) throws SQLException {
        qb.orderBy(Ocorrencia.COLUNA_DATA_HORA, false);
    }

    @Override
    protected OcorrenciaDTO prepararInsercao(OcorrenciaDTO novo) {
        return validar(novo);
    }

    @Override
    protected OcorrenciaDTO prepararAtualizacao(OcorrenciaDTO novo, OcorrenciaDTO atual) {
        return validar(novo);
    }

    private OcorrenciaDTO validar(OcorrenciaDTO ocorrencia) {
        RegrasOcorrencia.validar(ocorrencia, banco.getRelogio().instant());
        exigir(repositorios.etapas().buscarPorId(ocorrencia.etapaId()), NomesEntidade.ETAPA, ocorrencia.etapaId());
        return ocorrencia;
    }
}
