package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static br.ufg.inf.canteiro.orm.Exemplos.CPF_1;
import static br.ufg.inf.canteiro.orm.Exemplos.CPF_2;
import static br.ufg.inf.canteiro.orm.Exemplos.alocacao;
import static br.ufg.inf.canteiro.orm.Exemplos.comAtivo;
import static br.ufg.inf.canteiro.orm.Exemplos.funcionario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioFuncionarioTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        FuncionarioDTO salvo = novoFuncionario(CPF_1);

        assertThat(repos.funcionarios().buscarPorId(salvo.id())).contains(salvo);
        assertThat(repos.funcionarios().buscarPorCpf(CPF_1)).contains(salvo);
        assertThat(repos.funcionarios().listar()).containsExactly(salvo);

        FuncionarioDTO alterado = repos.funcionarios().atualizar(new FuncionarioDTO(salvo.id(), null, null, false,
                "João da Silva Souza", CPF_1, Funcao.MESTRE_DE_OBRAS, null, true));
        assertThat(repos.funcionarios().buscarPorId(salvo.id())).contains(alterado);

        repos.funcionarios().excluir(salvo.id());
        assertThat(repos.funcionarios().listar()).isEmpty();
        assertThat(repos.funcionarios().buscarPorCpf(CPF_1)).isEmpty();
    }

    @Test
    @DisplayName("CPF repetido entre funcionários ativos é rejeitado")
    void deveRejeitarCpfRepetidoQuandoOutroAtivoUsa() {
        novoFuncionario(CPF_1);

        assertThatThrownBy(() -> novoFuncionario(CPF_1))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining(CPF_1);
    }

    @Test
    @DisplayName("recadastrar o CPF de um funcionário excluído é permitido")
    void deveAceitarCpfQuandoFuncionarioAnteriorFoiExcluido() {
        FuncionarioDTO antigo = novoFuncionario(CPF_1);
        repos.funcionarios().excluir(antigo.id());

        assertThatCode(() -> novoFuncionario(CPF_1)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("CPF inválido lança ValidacaoException")
    void deveRejeitarQuandoCpfInvalido() {
        assertThatThrownBy(() -> novoFuncionario("12345678900"))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros()).containsKey("cpf"));
    }

    @Test
    @DisplayName("listarAtivos omite inativos e excluídos")
    void deveListarSoAtivosQuandoHaInativos() {
        FuncionarioDTO ativo = novoFuncionario(CPF_1);
        repos.funcionarios().inserir(comAtivo(funcionario(CPF_2), false));

        assertThat(repos.funcionarios().listarAtivos()).containsExactly(ativo);
    }

    @Test
    @DisplayName("excluir funcionário com alocação ativa é proibido e sugere inativar")
    void deveProibirExclusaoQuandoTemAlocacao() {
        FuncionarioDTO f = novoFuncionario(CPF_1);
        var alocacao = repos.alocacoes().inserir(alocacao(f.id(), novaObra().id(), LocalDate.of(2026, 2, 1), null));

        assertThatThrownBy(() -> repos.funcionarios().excluir(f.id()))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Inative");

        repos.alocacoes().excluir(alocacao.id());
        assertThatCode(() -> repos.funcionarios().excluir(f.id())).doesNotThrowAnyException();
    }
}
