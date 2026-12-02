package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasObra;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.ObraMapper;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Repositório de obras.
 *
 * <ul>
 *   <li>Inserção: status nulo vira {@link StatusObra#PLANEJADA}; valida com {@link RegrasObra#validar}.</li>
 *   <li>Atualização: valida e exige transição de status permitida em relação ao status <b>gravado</b>, inclusive
 *       "só conclui com todas as etapas gravadas concluídas" ({@link RegrasObra#validarMudancaDeStatus}).
 *       Alterar as datas da obra não revalida as etapas (modelo de domínio §2.9).</li>
 *   <li>Exclusão: cascata lógica para o alvará, as etapas (e, por elas, ocorrências e consumos) e as alocações.</li>
 * </ul>
 */
public class RepositorioObra extends RepositorioBase<Obra, ObraDTO> {

    RepositorioObra(Repositorios repositorios) {
        super(repositorios, Obra.class, ObraDTO.class, NomesEntidade.OBRA, ObraMapper::paraDTO,
                ObraMapper::paraEntidade);
    }

    /**
     * Lista as obras não excluídas com o status informado, por nome.
     *
     * @param status status desejado
     * @return obras com o status
     */
    public List<ObraDTO> listarPorStatus(StatusObra status) {
        Objects.requireNonNull(status, "status");
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Obra.COLUNA_STATUS, status);
            ordenar(qb);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Obra, String> qb) throws SQLException {
        qb.orderBy(Obra.COLUNA_NOME, true);
    }

    @Override
    protected ObraDTO prepararInsercao(ObraDTO novo) {
        ObraDTO obra = novo.status() != null ? novo : comStatus(novo, StatusObra.PLANEJADA);
        RegrasObra.validar(obra);
        return obra;
    }

    @Override
    protected ObraDTO prepararAtualizacao(ObraDTO novo, ObraDTO atual) {
        RegrasObra.validar(novo);
        if (novo.status() != atual.status()) {
            List<EtapaDTO> etapas = repositorios.etapas().listarPorObra(atual.id());
            RegrasObra.validarMudancaDeStatus(atual.status(), novo.status(), etapas);
        }
        return novo;
    }

    @Override
    protected void excluirDependentes(ObraDTO atual) {
        repositorios.alvaras().buscarPorObra(atual.id()).ifPresent(repositorios.alvaras()::excluirInterno);
        for (EtapaDTO etapa : repositorios.etapas().listarPorObra(atual.id())) {
            repositorios.etapas().excluirInterno(etapa);
        }
        for (AlocacaoDTO alocacao : repositorios.alocacoes().listarPorObra(atual.id())) {
            repositorios.alocacoes().excluirInterno(alocacao);
        }
    }

    private static ObraDTO comStatus(ObraDTO o, StatusObra status) {
        return new ObraDTO(o.id(), o.criadoEm(), o.atualizadoEm(), o.excluido(), o.nome(), o.endereco(), o.cidade(),
                o.uf(), o.responsavelTecnico(), o.dataInicio(), o.dataPrevistaFim(), status);
    }
}
