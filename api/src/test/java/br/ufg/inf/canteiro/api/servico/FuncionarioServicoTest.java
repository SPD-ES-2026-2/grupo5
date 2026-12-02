package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.FuncionarioRepositorio;
import br.ufg.inf.canteiro.comum.dto.FuncionarioDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FuncionarioServicoTest {

    @Mock
    private FuncionarioRepositorio funcionarios;
    @Mock
    private AlocacaoRepositorio alocacoes;
    @Mock
    private PublicadorEventos publicador;

    private FuncionarioServico servico;

    @BeforeEach
    void preparar() {
        servico = new FuncionarioServico(funcionarios, alocacoes, publicador, Exemplos.RELOGIO);
    }

    @Test
    @DisplayName("criar: CPF válido e livre é gravado e publica CREATE")
    void deveCriarQuandoCpfLivre() {
        FuncionarioDTO criado = servico.criar(Exemplos.funcionarioDTO("52998224725"));

        assertThat(criado.id()).isNotBlank();
        assertThat(criado.ativo()).isTrue();
        verify(funcionarios).insert(any(FuncionarioDocumento.class));
        verify(publicador).publicar(TipoOperacao.CREATE, criado);
    }

    @Test
    @DisplayName("criar: CPF já usado por funcionário não excluído gera RegraDeNegocioException")
    void deveRejeitarQuandoCpfDuplicado() {
        when(funcionarios.existsByCpfAndExcluidoFalseAndIdNot(eq("52998224725"), anyString())).thenReturn(true);

        assertThatThrownBy(() -> servico.criar(Exemplos.funcionarioDTO("52998224725")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("CPF");
        verify(funcionarios, never()).insert(any(FuncionarioDocumento.class));
    }

    @Test
    @DisplayName("criar: CPF com dígitos verificadores inválidos gera ValidacaoException")
    void deveRejeitarQuandoCpfInvalido() {
        assertThatThrownBy(() -> servico.criar(Exemplos.funcionarioDTO("12345678900")))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsEntry("cpf", "CPF inválido"));
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("atualizar: inativar mantém id e criadoEm e publica UPDATE")
    void deveInativarQuandoAtualiza() {
        FuncionarioDocumento atual = Exemplos.funcionarioDoc(true);
        when(funcionarios.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        FuncionarioDTO dados = Exemplos.funcionarioDTO("52998224725");
        FuncionarioDTO inativo = new FuncionarioDTO(null, null, null, false, dados.nome(), dados.cpf(),
                dados.funcao(), dados.telefone(), false);

        FuncionarioDTO atualizado = servico.atualizar(atual.getId(), inativo);

        assertThat(atualizado.ativo()).isFalse();
        assertThat(atualizado.criadoEm()).isEqualTo(Exemplos.ANTES);
        verify(funcionarios).existsByCpfAndExcluidoFalseAndIdNot("52998224725", atual.getId());
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizado);
    }

    @Test
    @DisplayName("excluir: funcionário com alocações ativas não pode ser excluído (sugere inativar)")
    void deveRejeitarExclusaoQuandoHaAlocacoes() {
        FuncionarioDocumento atual = Exemplos.funcionarioDoc(true);
        when(funcionarios.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(alocacoes.existsByFuncionarioIdAndExcluidoFalse(atual.getId())).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(atual.getId()))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("inative");
        assertThat(atual.isExcluido()).isFalse();
    }

    @Test
    @DisplayName("excluir: sem alocações, marca excluído e publica DELETE")
    void deveExcluirQuandoSemAlocacoes() {
        FuncionarioDocumento atual = Exemplos.funcionarioDoc(true);
        when(funcionarios.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));

        servico.excluir(atual.getId());

        assertThat(atual.isExcluido()).isTrue();
        assertThat(atual.getAtualizadoEm()).isEqualTo(Exemplos.AGORA);
        verify(publicador).publicar(eq(TipoOperacao.DELETE), any(FuncionarioDTO.class));
    }

    @Test
    @DisplayName("listar: filtra por ativo quando informado")
    void deveFiltrarPorAtivoQuandoInformado() {
        when(funcionarios.findByExcluidoFalseAndAtivoOrderByNomeAsc(true))
                .thenReturn(List.of(Exemplos.funcionarioDoc(true)));
        when(funcionarios.findByExcluidoFalseOrderByNomeAsc()).thenReturn(List.of());

        assertThat(servico.listar(true)).hasSize(1);
        assertThat(servico.listar(null)).isEmpty();
    }
}
