package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
import br.ufg.inf.canteiro.api.documento.FuncionarioDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.FuncionarioRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlocacaoDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlocacaoServicoTest {

    private static final LocalDate FEV = LocalDate.of(2026, 2, 1);
    private static final LocalDate JUN = LocalDate.of(2026, 6, 30);

    @Mock
    private AlocacaoRepositorio alocacoes;
    @Mock
    private ObraRepositorio obras;
    @Mock
    private FuncionarioRepositorio funcionarios;
    @Mock
    private PublicadorEventos publicador;

    private AlocacaoServico servico;
    private ObraDocumento obra;
    private FuncionarioDocumento funcionario;

    @BeforeEach
    void preparar() {
        servico = new AlocacaoServico(alocacoes, obras, funcionarios, publicador, Exemplos.RELOGIO);
        obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        funcionario = Exemplos.funcionarioDoc(true);
    }

    private void obraEFuncionarioExistem() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(funcionarios.findByIdAndExcluidoFalse(funcionario.getId())).thenReturn(Optional.of(funcionario));
    }

    @Test
    @DisplayName("criar: aloca funcionário ativo em obra em andamento e publica CREATE")
    void deveAlocarQuandoVinculosValidosESemSobreposicao() {
        obraEFuncionarioExistem();
        when(alocacoes.findByFuncionarioIdAndObraIdAndExcluidoFalse(funcionario.getId(), obra.getId()))
                .thenReturn(List.of(Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, JUN)));

        AlocacaoDTO criada = servico.criar(obra.getId(),
                Exemplos.alocacaoDTO(funcionario.getId(), JUN.plusDays(1), null));

        assertThat(criada.obraId()).isEqualTo(obra.getId());
        verify(alocacoes).insert(any(AlocacaoDocumento.class));
        verify(publicador).publicar(TipoOperacao.CREATE, criada);
    }

    @Test
    @DisplayName("criar: funcionário inativo gera RegraDeNegocioException")
    void deveRejeitarQuandoFuncionarioInativo() {
        funcionario.setAtivo(false);
        obraEFuncionarioExistem();

        assertThatThrownBy(() -> servico.criar(obra.getId(), Exemplos.alocacaoDTO(funcionario.getId(), FEV, null)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("inativo");
        verify(alocacoes, never()).insert(any(AlocacaoDocumento.class));
    }

    @Test
    @DisplayName("criar: obra concluída não aceita alocação")
    void deveRejeitarQuandoObraConcluida() {
        obra.setStatus(StatusObra.CONCLUIDA);
        obraEFuncionarioExistem();

        assertThatThrownBy(() -> servico.criar(obra.getId(), Exemplos.alocacaoDTO(funcionario.getId(), FEV, null)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("concluída");
    }

    @Test
    @DisplayName("criar: período sobreposto ao de outra alocação do funcionário na obra é rejeitado")
    void deveRejeitarQuandoPeriodoSobreposto() {
        obraEFuncionarioExistem();
        when(alocacoes.findByFuncionarioIdAndObraIdAndExcluidoFalse(funcionario.getId(), obra.getId()))
                .thenReturn(List.of(Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, null)));

        assertThatThrownBy(() -> servico.criar(obra.getId(),
                Exemplos.alocacaoDTO(funcionario.getId(), JUN, null)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("sobrepõe");
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("criar: funcionário inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradoQuandoFuncionarioInexistente() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        String outro = Exemplos.id();
        when(funcionarios.findByIdAndExcluidoFalse(outro)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar(obra.getId(), Exemplos.alocacaoDTO(outro, FEV, null)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("criar: dataFim anterior ao início gera ValidacaoException antes de consultar o funcionário")
    void deveRejeitarQuandoDataFimAntesDoInicio() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));

        assertThatThrownBy(() -> servico.criar(obra.getId(),
                Exemplos.alocacaoDTO(funcionario.getId(), JUN, FEV)))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("dataFim"));
        verifyNoInteractions(funcionarios);
    }

    @Test
    @DisplayName("atualizar: encerrar o período em obra concluída é permitido (mesmo funcionário)")
    void deveEncerrarPeriodoQuandoObraConcluidaEMesmoFuncionario() {
        obra.setStatus(StatusObra.CONCLUIDA);
        AlocacaoDocumento atual = Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, null);
        when(alocacoes.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        obraEFuncionarioExistem();
        when(alocacoes.findByFuncionarioIdAndObraIdAndExcluidoFalse(funcionario.getId(), obra.getId()))
                .thenReturn(List.of(atual));

        AlocacaoDTO atualizada = servico.atualizar(atual.getId(),
                Exemplos.alocacaoDTO(funcionario.getId(), FEV, JUN));

        assertThat(atualizada.dataFim()).isEqualTo(JUN);
        assertThat(atualizada.id()).isEqualTo(atual.getId());
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizada);
    }

    @Test
    @DisplayName("atualizar: trocar para um funcionário inativo é rejeitado")
    void deveRejeitarQuandoTrocaParaFuncionarioInativo() {
        AlocacaoDocumento atual = Exemplos.alocacaoDoc(Exemplos.id(), obra.getId(), FEV, null);
        funcionario.setAtivo(false);
        when(alocacoes.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        obraEFuncionarioExistem();

        assertThatThrownBy(() -> servico.atualizar(atual.getId(),
                Exemplos.alocacaoDTO(funcionario.getId(), FEV, null)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("listarPorFuncionario: navega a relação N:M pelo lado do funcionário")
    void deveListarObrasDoFuncionarioQuandoExiste() {
        when(funcionarios.findByIdAndExcluidoFalse(funcionario.getId())).thenReturn(Optional.of(funcionario));
        when(alocacoes.findByFuncionarioIdAndExcluidoFalseOrderByDataInicioAsc(funcionario.getId())).thenReturn(
                List.of(Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, null),
                        Exemplos.alocacaoDoc(funcionario.getId(), Exemplos.id(), FEV, null)));

        assertThat(servico.listarPorFuncionario(funcionario.getId())).hasSize(2)
                .allMatch(a -> a.funcionarioId().equals(funcionario.getId()));
    }

    @Test
    @DisplayName("listarPorObra: navega a relação N:M pelo lado da obra")
    void deveListarEquipeQuandoObraExiste() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(
                List.of(Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, null)));

        assertThat(servico.listarPorObra(obra.getId())).singleElement()
                .extracting(AlocacaoDTO::obraId).isEqualTo(obra.getId());
    }

    @Test
    @DisplayName("excluir: marca a alocação como excluída e publica DELETE")
    void deveExcluirLogicamenteQuandoAlocacaoExiste() {
        AlocacaoDocumento atual = Exemplos.alocacaoDoc(funcionario.getId(), obra.getId(), FEV, null);
        when(alocacoes.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));

        servico.excluir(atual.getId());

        assertThat(atual.isExcluido()).isTrue();
        verify(alocacoes).save(atual);
        verify(publicador).publicar(any(TipoOperacao.class), any(AlocacaoDTO.class));
    }
}
