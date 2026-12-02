package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasAlocacao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.AlocacaoMapper;
import br.ufg.inf.canteiro.orm.modelo.Alocacao;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Repositório de alocações (associativa N:M Funcionário–Obra).
 *
 * <p>Antes de gravar: valida campos ({@link RegrasAlocacao#validar}), exige funcionário e obra existentes e não
 * excluídos, exige funcionário ativo e obra não concluída ({@link RegrasAlocacao#validarVinculos}) e proíbe
 * sobreposição de períodos do mesmo funcionário na mesma obra ({@link RegrasAlocacao#validarSobreposicao}).</p>
 *
 * <p>Na atualização, os vínculos (ativo/não concluída) só são verificados se o funcionário ou a obra mudarem:
 * assim é possível, por exemplo, encerrar ({@code dataFim}) a alocação de um funcionário que já foi inativado.</p>
 */
public class RepositorioAlocacao extends RepositorioBase<Alocacao, AlocacaoDTO> {

    RepositorioAlocacao(Repositorios repositorios) {
        super(repositorios, Alocacao.class, AlocacaoDTO.class, NomesEntidade.ALOCACAO, AlocacaoMapper::paraDTO,
                AlocacaoMapper::paraEntidade);
    }

    /**
     * Lista as alocações não excluídas da obra (equipe da obra), por data de início.
     *
     * @param obraId id da obra
     * @return alocações da obra
     */
    public List<AlocacaoDTO> listarPorObra(String obraId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Alocacao.COLUNA_OBRA, arg(obraId));
            ordenar(qb);
        });
    }

    /**
     * Lista as alocações não excluídas do funcionário (obras em que trabalha ou trabalhou), por data de início.
     *
     * @param funcionarioId id do funcionário
     * @return alocações do funcionário
     */
    public List<AlocacaoDTO> listarPorFuncionario(String funcionarioId) {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false)
                    .and().eq(Alocacao.COLUNA_FUNCIONARIO, arg(funcionarioId));
            ordenar(qb);
        });
    }

    /**
     * Lista as alocações vigentes na data: não excluídas, iniciadas até a data e sem fim ou com fim a partir dela
     * (mesmo critério de {@link RegrasAlocacao#vigenteEm}).
     *
     * @param data data de referência
     * @return alocações vigentes em todas as obras
     */
    public List<AlocacaoDTO> vigentesEm(LocalDate data) {
        Objects.requireNonNull(data, "data");
        return consultar(qb -> {
            var where = qb.where();
            where.and(where.eq(EntidadeBase.COLUNA_EXCLUIDO, false),
                    where.le(Alocacao.COLUNA_DATA_INICIO, arg(data)),
                    where.or(where.isNull(Alocacao.COLUNA_DATA_FIM), where.ge(Alocacao.COLUNA_DATA_FIM, arg(data))));
            ordenar(qb);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Alocacao, String> qb) throws SQLException {
        qb.orderBy(Alocacao.COLUNA_DATA_INICIO, true);
    }

    @Override
    protected AlocacaoDTO prepararInsercao(AlocacaoDTO novo) {
        return validar(novo, true);
    }

    @Override
    protected AlocacaoDTO prepararAtualizacao(AlocacaoDTO novo, AlocacaoDTO atual) {
        boolean vinculosMudaram = !Objects.equals(novo.funcionarioId(), atual.funcionarioId())
                || !Objects.equals(novo.obraId(), atual.obraId());
        return validar(novo, vinculosMudaram);
    }

    private AlocacaoDTO validar(AlocacaoDTO alocacao, boolean verificarVinculos) {
        RegrasAlocacao.validar(alocacao);
        FuncionarioDTO funcionario = exigir(repositorios.funcionarios().buscarPorId(alocacao.funcionarioId()),
                NomesEntidade.FUNCIONARIO, alocacao.funcionarioId());
        ObraDTO obra = exigir(repositorios.obras().buscarPorId(alocacao.obraId()), NomesEntidade.OBRA,
                alocacao.obraId());
        if (verificarVinculos) {
            RegrasAlocacao.validarVinculos(funcionario, obra);
        }
        RegrasAlocacao.validarSobreposicao(alocacao, listarPorFuncionario(alocacao.funcionarioId()));
        return alocacao;
    }
}
