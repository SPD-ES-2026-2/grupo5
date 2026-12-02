package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.RegrasFuncionario;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.orm.mapper.FuncionarioMapper;
import br.ufg.inf.canteiro.orm.modelo.EntidadeBase;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;
import com.j256.ormlite.stmt.QueryBuilder;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Repositório de funcionários.
 *
 * <p>Antes de gravar: valida com {@link RegrasFuncionario#validar} (CPF e telefone sem máscara) e exige CPF único
 * entre os funcionários não excluídos (índice {@code ux_funcionario_cpf} como garantia final). A exclusão é
 * proibida se o funcionário tiver alocações não excluídas; nesse caso a mensagem sugere inativá-lo.</p>
 */
public class RepositorioFuncionario extends RepositorioBase<Funcionario, FuncionarioDTO> {

    RepositorioFuncionario(Repositorios repositorios) {
        super(repositorios, Funcionario.class, FuncionarioDTO.class, NomesEntidade.FUNCIONARIO,
                FuncionarioMapper::paraDTO, FuncionarioMapper::paraEntidade);
    }

    /**
     * Busca o funcionário não excluído com o CPF informado.
     *
     * @param cpf CPF com 11 dígitos, sem máscara
     * @return o funcionário, se houver
     */
    public Optional<FuncionarioDTO> buscarPorCpf(String cpf) {
        if (cpf == null) {
            return Optional.empty();
        }
        return consultarPrimeiro(qb -> qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false)
                .and().eq(Funcionario.COLUNA_CPF, arg(cpf)));
    }

    /**
     * Lista os funcionários não excluídos e ativos (os que podem ser alocados), por nome.
     *
     * @return funcionários ativos
     */
    public List<FuncionarioDTO> listarAtivos() {
        return consultar(qb -> {
            qb.where().eq(EntidadeBase.COLUNA_EXCLUIDO, false).and().eq(Funcionario.COLUNA_ATIVO, true);
            ordenar(qb);
        });
    }

    @Override
    protected void ordenar(QueryBuilder<Funcionario, String> qb) throws SQLException {
        qb.orderBy(Funcionario.COLUNA_NOME, true);
    }

    @Override
    protected FuncionarioDTO prepararInsercao(FuncionarioDTO novo) {
        return validar(novo);
    }

    @Override
    protected FuncionarioDTO prepararAtualizacao(FuncionarioDTO novo, FuncionarioDTO atual) {
        return validar(novo);
    }

    @Override
    protected void verificarExclusao(FuncionarioDTO atual) {
        if (!repositorios.alocacoes().listarPorFuncionario(atual.id()).isEmpty()) {
            throw new RegraDeNegocioException("O funcionário " + atual.nome() + " possui alocações e não pode ser "
                    + "excluído. Inative-o em vez de excluir.");
        }
    }

    private FuncionarioDTO validar(FuncionarioDTO funcionario) {
        RegrasFuncionario.validar(funcionario);
        buscarPorCpf(funcionario.cpf())
                .filter(outro -> !outro.id().equals(funcionario.id()))
                .ifPresent(outro -> {
                    throw new RegraDeNegocioException("Já existe um funcionário cadastrado com o CPF "
                            + funcionario.cpf() + " (" + outro.nome() + ").");
                });
        return funcionario;
    }
}
