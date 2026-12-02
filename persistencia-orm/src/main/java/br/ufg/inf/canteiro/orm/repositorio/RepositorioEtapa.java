package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasEtapa;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.EtapaMapper;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.util.List;

/**
 * Repositório de etapas (lado "N" de Obra 1:N Etapa).
 *
 * <p>Antes de gravar: carrega a obra (existente e não excluída), valida campos e datas dentro da obra
 * ({@link RegrasEtapa#validar}), exige ordem livre entre as etapas ativas da obra ({@link RegrasEtapa#validarOrdem})
 * e <b>sempre</b> recalcula o status a partir do percentual ({@link RegrasEtapa#statusPara}), ignorando o status
 * recebido. Excluir uma etapa exclui logicamente suas ocorrências e consumos.</p>
 */
public class RepositorioEtapa extends RepositorioBase<Etapa, EtapaDTO> {

    RepositorioEtapa(Repositorios repositorios) {
        super(repositorios, Etapa.class, EtapaDTO.class, NomesEntidade.ETAPA, EtapaMapper::paraDTO,
                EtapaMapper::paraEntidade);
    }

    /**
     * Lista as etapas não excluídas da obra, em ordem crescente de {@code ordem}.
     *
     * @param obraId id da obra
     * @return etapas da obra
     */
    public List<EtapaDTO> listarPorObra(String obraId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Etapa.COLUNA_OBRA, arg(obraId));
            qb.orderBy(Etapa.COLUNA_ORDEM, true);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Etapa, String> qb) throws SQLException {
        qb.orderBy(Etapa.COLUNA_OBRA, true).orderBy(Etapa.COLUNA_ORDEM, true);
    }

    @Override
    protected EtapaDTO prepararInsercao(EtapaDTO novo) {
        return validarEDerivarStatus(novo);
    }

    @Override
    protected EtapaDTO prepararAtualizacao(EtapaDTO novo, EtapaDTO atual) {
        return validarEDerivarStatus(novo);
    }

    @Override
    protected void excluirDependentes(EtapaDTO atual) {
        for (OcorrenciaDTO ocorrencia : repositorios.ocorrencias().listarPorEtapa(atual.id())) {
            repositorios.ocorrencias().excluirInterno(ocorrencia);
        }
        for (ConsumoDTO consumo : repositorios.consumos().listarPorEtapa(atual.id())) {
            repositorios.consumos().excluirInterno(consumo);
        }
    }

    private EtapaDTO validarEDerivarStatus(EtapaDTO etapa) {
        ObraDTO obra = repositorios.obras().buscarPorId(etapa.obraId()).orElse(null);
        RegrasEtapa.validar(etapa, obra);
        if (obra == null) {
            throw new EntidadeNaoEncontradaException(NomesEntidade.OBRA, etapa.obraId());
        }
        RegrasEtapa.validarOrdem(etapa, listarPorObra(etapa.obraId()));
        return new EtapaDTO(etapa.id(), etapa.criadoEm(), etapa.atualizadoEm(), etapa.excluido(), etapa.obraId(),
                etapa.nome(), etapa.ordem(), etapa.dataInicioPrevista(), etapa.dataFimPrevista(),
                etapa.percentualConcluido(), RegrasEtapa.statusPara(etapa.percentualConcluido()));
    }
}
