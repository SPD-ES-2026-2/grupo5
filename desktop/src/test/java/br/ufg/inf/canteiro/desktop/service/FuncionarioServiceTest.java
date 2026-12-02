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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FuncionarioService")
class FuncionarioServiceTest extends CenarioDeTeste {

    private FuncionarioService service;

    @BeforeEach
    void criarService() {
        service = new FuncionarioService(repos, RELOGIO);
    }

    private static FuncionarioDTO formulario(String nome, String cpf, String telefone) {
        return new FuncionarioDTO(null, null, null, false, nome, cpf, Funcao.ELETRICISTA, telefone, true);
    }

    @Test
    @DisplayName("grava CPF e telefone só com dígitos quando digitados com máscara")
    void deveNormalizarCpfETelefoneQuandoDigitadosComMascara() {
        FuncionarioDTO salvo = service.salvar(formulario(" Carlos Lima ", "529.982.247-25", "(62) 98888-7777"));

        assertThat(salvo.cpf()).isEqualTo(CPF_VALIDO);
        assertThat(salvo.telefone()).isEqualTo("62988887777");
        assertThat(salvo.nome()).isEqualTo("Carlos Lima");
    }

    @Test
    @DisplayName("telefone em branco vira nulo e CPF inválido aponta o campo cpf")
    void deveApontarCpfQuandoInvalido() {
        assertThat(service.salvar(formulario("Carlos Lima", CPF_VALIDO, "  ")).telefone()).isNull();

        assertThatThrownBy(() -> service.salvar(formulario("Outro", "123.456.789-00", null)))
                .isInstanceOf(ValidacaoException.class)
                .satisfies(e -> assertThat(((ValidacaoException) e).getErros()).containsKey("cpf"));
    }

    @Test
    @DisplayName("recusa CPF já cadastrado")
    void deveRecusarQuandoCpfRepetido() {
        service.salvar(formulario("Carlos Lima", CPF_VALIDO, null));

        assertThatThrownBy(() -> service.salvar(formulario("Outro Nome", "529.982.247-25", null)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("busca por nome ou CPF e esconde inativos quando pedido")
    void deveFiltrarQuandoBuscarEInativar() {
        FuncionarioDTO carlos = service.salvar(formulario("Carlos Lima", CPF_VALIDO, null));
        service.salvar(formulario("Beatriz Melo", CPF_VALIDO_2, null));

        service.inativar(carlos.id());

        assertThat(service.listar("", true)).extracting(FuncionarioDTO::nome)
                .containsExactly("Beatriz Melo", "Carlos Lima");
        assertThat(service.listar(null, false)).extracting(FuncionarioDTO::nome).containsExactly("Beatriz Melo");
        assertThat(service.listar("529.982", true)).extracting(FuncionarioDTO::nome).containsExactly("Carlos Lima");
        assertThat(service.listar("bea", true)).extracting(FuncionarioDTO::nome).containsExactly("Beatriz Melo");
        assertThat(service.listarAtivos()).hasSize(1);
        assertThat(service.reativar(carlos.id()).ativo()).isTrue();
    }

    @Test
    @DisplayName("recusa excluir funcionário com alocação e lista as obras em que está alocado")
    void deveRecusarExclusaoEListarObrasQuandoAlocado() {
        FuncionarioDTO carlos = service.salvar(formulario("Carlos Lima", CPF_VALIDO, null));
        ObraDTO obra = novaObra("Edifício Cerrado");
        repos.alocacoes().inserir(new AlocacaoDTO(null, null, null, false, carlos.id(), obra.id(), Funcao.ELETRICISTA,
                HOJE.minusDays(5), null));

        List<LinhaAlocacao> alocacoes = service.alocacoesDoFuncionario(carlos.id());

        assertThat(alocacoes).extracting(LinhaAlocacao::nomeObra).containsExactly("Edifício Cerrado");
        assertThat(alocacoes.get(0).vigente()).isTrue();
        assertThatThrownBy(() -> service.excluir(carlos.id())).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("exclui funcionário sem alocações")
    void deveExcluirQuandoSemAlocacoes() {
        FuncionarioDTO carlos = service.salvar(formulario("Carlos Lima", CPF_VALIDO, null));

        service.excluir(carlos.id());

        assertThat(service.listar(null, true)).isEmpty();
    }
}
