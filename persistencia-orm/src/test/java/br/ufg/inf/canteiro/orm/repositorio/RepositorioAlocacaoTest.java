package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.Alocacao;
import br.ufg.inf.canteiro.orm.modelo.Funcionario;
import br.ufg.inf.canteiro.orm.modelo.Obra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static br.ufg.inf.canteiro.orm.Exemplos.CPF_1;
import static br.ufg.inf.canteiro.orm.Exemplos.CPF_2;
import static br.ufg.inf.canteiro.orm.Exemplos.alocacao;
import static br.ufg.inf.canteiro.orm.Exemplos.comAtivo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioAlocacaoTest extends TesteComBanco {

    private static final LocalDate FEV = LocalDate.of(2026, 2, 1);
    private static final LocalDate MAR = LocalDate.of(2026, 3, 31);

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        FuncionarioDTO f = novoFuncionario(CPF_1);
        ObraDTO obra = novaObra();
        AlocacaoDTO salva = repos.alocacoes().inserir(alocacao(f.id(), obra.id(), FEV, null));

        assertThat(repos.alocacoes().buscarPorId(salva.id())).contains(salva);
        assertThat(repos.alocacoes().listar()).containsExactly(salva);

        AlocacaoDTO encerrada = repos.alocacoes().atualizar(alocacaoComId(salva, FEV, MAR));
        assertThat(repos.alocacoes().buscarPorId(salva.id())).map(AlocacaoDTO::dataFim).contains(MAR);
        assertThat(encerrada.dataFim()).isEqualTo(MAR);

        repos.alocacoes().excluir(salva.id());
        assertThat(repos.alocacoes().listar()).isEmpty();
    }

    @Test
    @DisplayName("N:M navegável dos dois lados: obras do funcionário e equipe da obra")
    void deveNavegarDosDoisLadosQuandoHaAlocacoes() {
        FuncionarioDTO joao = novoFuncionario(CPF_1);
        FuncionarioDTO maria = novoFuncionario(CPF_2);
        ObraDTO ipe = novaObra();
        ObraDTO cerrado = repos.obras().inserir(Exemplos.obra("Edifício Cerrado"));
        repos.alocacoes().inserir(alocacao(joao.id(), ipe.id(), FEV, null));
        repos.alocacoes().inserir(alocacao(joao.id(), cerrado.id(), FEV, null));
        repos.alocacoes().inserir(alocacao(maria.id(), ipe.id(), FEV, null));

        assertThat(repos.alocacoes().listarPorFuncionario(joao.id())).extracting(AlocacaoDTO::obraId)
                .containsExactlyInAnyOrder(ipe.id(), cerrado.id());
        assertThat(repos.alocacoes().listarPorObra(ipe.id())).extracting(AlocacaoDTO::funcionarioId)
                .containsExactlyInAnyOrder(joao.id(), maria.id());

        Funcionario joaoEntidade = repos.funcionarios().buscarEntidadePorId(joao.id()).orElseThrow();
        Obra ipeEntidade = repos.obras().buscarEntidadePorId(ipe.id()).orElseThrow();
        assertThat(joaoEntidade.getAlocacoes()).extracting(Alocacao::getObraId)
                .containsExactlyInAnyOrder(ipe.id(), cerrado.id());
        assertThat(ipeEntidade.getAlocacoes()).extracting(Alocacao::getFuncionarioId)
                .containsExactlyInAnyOrder(joao.id(), maria.id());
    }

    @Test
    @DisplayName("período sobreposto do mesmo funcionário na mesma obra é rejeitado")
    void deveRejeitarQuandoPeriodosSeSobrepoem() {
        FuncionarioDTO f = novoFuncionario(CPF_1);
        ObraDTO obra = novaObra();
        repos.alocacoes().inserir(alocacao(f.id(), obra.id(), FEV, MAR));

        assertThatThrownBy(() -> repos.alocacoes().inserir(alocacao(f.id(), obra.id(), MAR, null)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("sobrepõe");
    }

    @Test
    @DisplayName("períodos adjacentes na mesma obra e simultâneos em obras diferentes são aceitos")
    void deveAceitarQuandoPeriodosNaoSeSobrepoem() {
        FuncionarioDTO f = novoFuncionario(CPF_1);
        ObraDTO obra = novaObra();
        ObraDTO outra = repos.obras().inserir(Exemplos.obra("Edifício Cerrado"));
        repos.alocacoes().inserir(alocacao(f.id(), obra.id(), FEV, MAR));

        assertThatCode(() -> repos.alocacoes().inserir(alocacao(f.id(), obra.id(), MAR.plusDays(1), null)))
                .doesNotThrowAnyException();
        assertThatCode(() -> repos.alocacoes().inserir(alocacao(f.id(), outra.id(), FEV, null)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("funcionário inativo ou obra concluída não aceitam nova alocação")
    void deveRejeitarQuandoFuncionarioInativoOuObraConcluida() {
        FuncionarioDTO inativo = repos.funcionarios().inserir(comAtivo(Exemplos.funcionario(CPF_1), false));
        FuncionarioDTO ativo = novoFuncionario(CPF_2);
        ObraDTO obra = novaObra();
        ObraDTO concluida = repos.obras().inserir(Exemplos.comStatus(Exemplos.obra("Casa Aroeira"),
                StatusObra.CONCLUIDA));

        assertThatThrownBy(() -> repos.alocacoes().inserir(alocacao(inativo.id(), obra.id(), FEV, null)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("inativo");
        assertThatThrownBy(() -> repos.alocacoes().inserir(alocacao(ativo.id(), concluida.id(), FEV, null)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("concluída");
    }

    @Test
    @DisplayName("é possível encerrar a alocação de um funcionário que foi inativado depois")
    void devePermitirEncerrarQuandoFuncionarioFoiInativado() {
        FuncionarioDTO f = novoFuncionario(CPF_1);
        AlocacaoDTO aberta = repos.alocacoes().inserir(alocacao(f.id(), novaObra().id(), FEV, null));
        repos.funcionarios().atualizar(comAtivo(f, false));

        AlocacaoDTO encerrada = repos.alocacoes().atualizar(alocacaoComId(aberta, FEV, MAR));

        assertThat(encerrada.dataFim()).isEqualTo(MAR);
    }

    @Test
    @DisplayName("vigentesEm devolve só alocações iniciadas e não encerradas na data")
    void deveFiltrarPorDataQuandoConsultaVigentes() {
        ObraDTO obra = novaObra();
        FuncionarioDTO f1 = novoFuncionario(CPF_1);
        FuncionarioDTO f2 = novoFuncionario(CPF_2);
        AlocacaoDTO encerrada = repos.alocacoes().inserir(alocacao(f1.id(), obra.id(), FEV, MAR));
        AlocacaoDTO aberta = repos.alocacoes().inserir(alocacao(f2.id(), obra.id(), FEV, null));
        AlocacaoDTO futura = repos.alocacoes().inserir(alocacao(f1.id(), obra.id(), LocalDate.of(2026, 6, 1), null));

        assertThat(repos.alocacoes().vigentesEm(LocalDate.of(2026, 3, 31))).containsExactlyInAnyOrder(encerrada, aberta);
        assertThat(repos.alocacoes().vigentesEm(LocalDate.of(2026, 4, 1))).containsExactly(aberta);
        assertThat(repos.alocacoes().vigentesEm(LocalDate.of(2026, 6, 1))).containsExactlyInAnyOrder(aberta, futura);
    }

    @Test
    @DisplayName("funcionário ou obra inexistente lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoReferenciaNaoExiste() {
        FuncionarioDTO f = novoFuncionario(CPF_1);

        assertThatThrownBy(() -> repos.alocacoes().inserir(alocacao(Exemplos.id(), novaObra().id(), FEV, null)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        assertThatThrownBy(() -> repos.alocacoes().inserir(alocacao(f.id(), Exemplos.id(), FEV, null)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    private static AlocacaoDTO alocacaoComId(AlocacaoDTO a, LocalDate inicio, LocalDate fim) {
        return new AlocacaoDTO(a.id(), null, null, false, a.funcionarioId(), a.obraId(), a.funcaoNaObra(), inicio, fim);
    }
}
