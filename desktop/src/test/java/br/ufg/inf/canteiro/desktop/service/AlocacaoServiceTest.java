package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.Funcao;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.model.LinhaAlocacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("AlocacaoService")
class AlocacaoServiceTest extends CenarioDeTeste {

    private AlocacaoService service;
    private FuncionarioService funcionarios;
    private ObraDTO obra;
    private FuncionarioDTO joao;

    @BeforeEach
    void criarService() {
        service = new AlocacaoService(repos, RELOGIO);
        funcionarios = new FuncionarioService(repos, RELOGIO);
        obra = novaObra("Edifício Cerrado");
        joao = novoFuncionario("João da Silva", CPF_VALIDO);
    }

    private AlocacaoDTO alocacao(String id, LocalDate inicio, LocalDate fim) {
        return new AlocacaoDTO(id, null, null, false, joao.id(), obra.id(), Funcao.MESTRE_DE_OBRAS, inicio, fim);
    }

    @Test
    @DisplayName("aloca funcionário ativo e lista a equipe com o nome e a vigência")
    void deveListarEquipeComNomeQuandoAlocar() {
        service.salvar(alocacao(null, HOJE.minusDays(30), null));

        List<LinhaAlocacao> equipe = service.listarPorObra(obra.id());

        assertThat(equipe).hasSize(1);
        assertThat(equipe.get(0).nomeFuncionario()).isEqualTo("João da Silva");
        assertThat(equipe.get(0).nomeObra()).isEqualTo("Edifício Cerrado");
        assertThat(equipe.get(0).vigente()).isTrue();
        assertThat(equipe.get(0).alocacao().funcaoNaObra()).isEqualTo(Funcao.MESTRE_DE_OBRAS);
    }

    @Test
    @DisplayName("recusa período sobreposto do mesmo funcionário na mesma obra (fim nulo = em aberto)")
    void deveRecusarQuandoPeriodoSobreposto() {
        service.salvar(alocacao(null, LocalDate.of(2026, 2, 1), null));

        assertThatThrownBy(() -> service.salvar(alocacao(null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("permite um novo período depois de encerrar a alocação anterior")
    void devePermitirNovoPeriodoQuandoAnteriorEncerrado() {
        AlocacaoDTO primeira = service.salvar(alocacao(null, LocalDate.of(2026, 2, 1), null));

        AlocacaoDTO encerrada = service.encerrar(primeira.id(), LocalDate.of(2026, 6, 30));
        service.salvar(alocacao(null, LocalDate.of(2026, 9, 1), null));

        assertThat(encerrada.dataFim()).isEqualTo(LocalDate.of(2026, 6, 30));
        assertThat(service.listarPorObra(obra.id())).extracting(LinhaAlocacao::vigente).containsExactly(false, true);
    }

    @Test
    @DisplayName("recusa alocar funcionário inativo, mas o mantém na lista ao editar a alocação dele")
    void deveRecusarInativoEManterNaEdicaoQuandoInativado() {
        AlocacaoDTO existente = service.salvar(alocacao(null, HOJE, null));
        funcionarios.inativar(joao.id());
        FuncionarioDTO maria = novoFuncionario("Maria Souza", CPF_VALIDO_2);

        assertThat(service.funcionariosParaAlocar(null)).extracting(FuncionarioDTO::nome)
                .containsExactly("Maria Souza");
        assertThat(service.funcionariosParaAlocar(existente.funcionarioId())).extracting(FuncionarioDTO::nome)
                .containsExactly("João da Silva", "Maria Souza");
        assertThatThrownBy(() -> service.salvar(alocacao(null, HOJE.plusYears(1), null)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThat(maria.ativo()).isTrue();
    }

    @Test
    @DisplayName("aponta o campo funcionarioId quando nenhum funcionário é escolhido")
    void deveApontarCampoQuandoSemFuncionario() {
        AlocacaoDTO semFuncionario = new AlocacaoDTO(null, null, null, false, null, obra.id(), Funcao.PEDREIRO, HOJE,
                null);

        assertThatThrownBy(() -> service.salvar(semFuncionario)).isInstanceOf(ValidacaoException.class)
                .satisfies(e -> assertThat(((ValidacaoException) e).getErros()).containsKey("funcionarioId"));
    }

    @Test
    @DisplayName("remove a alocação da equipe")
    void deveExcluirQuandoSolicitado() {
        AlocacaoDTO a = service.salvar(alocacao(null, HOJE, null));

        service.excluir(a.id());

        assertThat(service.listarPorObra(obra.id())).isEmpty();
    }
}
