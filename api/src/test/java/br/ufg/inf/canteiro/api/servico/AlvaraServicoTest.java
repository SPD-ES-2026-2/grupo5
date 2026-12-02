package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.AlvaraEmbutido;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlvaraServicoTest {

    @Mock
    private ObraRepositorio obras;
    @Mock
    private PublicadorEventos publicador;

    private AlvaraServico servico;
    private ObraDocumento obra;

    @BeforeEach
    void preparar() {
        servico = new AlvaraServico(obras, publicador, Exemplos.RELOGIO);
        obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
    }

    @Test
    @DisplayName("salvar: obra sem alvará recebe alvará com id novo, embutido no documento, e publica CREATE")
    void deveCriarAlvaraEmbutidoQuandoObraNaoTemAlvara() {
        AlvaraDTO salvo = servico.salvar(obra.getId(), Exemplos.alvaraDTO(obra.getId(), "ALV-2026/0107"));

        assertThat(salvo.id()).isNotBlank();
        assertThat(salvo.obraId()).isEqualTo(obra.getId());
        assertThat(salvo.criadoEm()).isEqualTo(Exemplos.AGORA);
        assertThat(obra.getAlvara().getId()).isEqualTo(salvo.id());
        assertThat(obra.getAlvara().getNumero()).isEqualTo("ALV-2026/0107");
        verify(obras).save(obra);
        verify(publicador).publicar(TipoOperacao.CREATE, salvo);
    }

    @Test
    @DisplayName("salvar: substituir o alvará ativo mantém id e criadoEm e publica UPDATE")
    void deveManterIdQuandoSubstituiAlvaraAtivo() {
        AlvaraEmbutido atual = Exemplos.alvaraEmbutido(false);
        obra.setAlvara(atual);
        String idAtual = atual.getId();

        AlvaraDTO salvo = servico.salvar(obra.getId(), Exemplos.alvaraDTO(obra.getId(), "ALV-2026/0200"));

        assertThat(salvo.id()).isEqualTo(idAtual);
        assertThat(salvo.criadoEm()).isEqualTo(Exemplos.ANTES);
        assertThat(salvo.atualizadoEm()).isEqualTo(Exemplos.AGORA);
        assertThat(obra.getAlvara().getNumero()).isEqualTo("ALV-2026/0200");
        verify(publicador).publicar(TipoOperacao.UPDATE, salvo);
    }

    @Test
    @DisplayName("salvar: com o alvará anterior excluído, cria um novo id")
    void deveGerarNovoIdQuandoAlvaraAnteriorExcluido() {
        AlvaraEmbutido excluido = Exemplos.alvaraEmbutido(true);
        obra.setAlvara(excluido);

        AlvaraDTO salvo = servico.salvar(obra.getId(), Exemplos.alvaraDTO(obra.getId(), "ALV-2026/0042"));

        assertThat(salvo.id()).isNotEqualTo(excluido.getId());
        assertThat(salvo.excluido()).isFalse();
        verify(publicador).publicar(TipoOperacao.CREATE, salvo);
    }

    @Test
    @DisplayName("salvar: número já usado por alvará ativo de outra obra gera RegraDeNegocioException")
    void deveRejeitarQuandoNumeroDuplicado() {
        when(obras.existsByAlvaraNumeroAndAlvaraExcluidoFalseAndIdNot("ALV-2026/0042", obra.getId()))
                .thenReturn(true);

        assertThatThrownBy(() -> servico.salvar(obra.getId(), Exemplos.alvaraDTO(obra.getId(), "ALV-2026/0042")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("ALV-2026/0042");
        verify(obras, never()).save(any());
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("salvar: validade anterior à emissão gera ValidacaoException")
    void deveRejeitarQuandoValidadeAntesDaEmissao() {
        AlvaraDTO invalido = new AlvaraDTO(null, null, null, false, obra.getId(), "ALV-1", "SEPLANH",
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1));

        assertThatThrownBy(() -> servico.salvar(obra.getId(), invalido))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("dataValidade"));
    }

    @Test
    @DisplayName("excluir: marca alvara.excluido = true sem remover o subdocumento e publica DELETE")
    void deveMarcarExcluidoQuandoExcluiAlvara() {
        AlvaraEmbutido atual = Exemplos.alvaraEmbutido(false);
        obra.setAlvara(atual);

        servico.excluir(obra.getId());

        assertThat(obra.getAlvara()).isSameAs(atual);
        assertThat(atual.isExcluido()).isTrue();
        assertThat(atual.getAtualizadoEm()).isEqualTo(Exemplos.AGORA);
        verify(obras).save(obra);
        verify(publicador).publicar(any(TipoOperacao.class), any(AlvaraDTO.class));
    }

    @Test
    @DisplayName("buscar: alvará excluído é tratado como inexistente (404)")
    void deveLancarNaoEncontradoQuandoAlvaraExcluido() {
        obra.setAlvara(Exemplos.alvaraEmbutido(true));

        assertThatThrownBy(() -> servico.buscar(obra.getId())).isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("buscar: devolve o alvará ativo com o obraId da obra que o contém")
    void deveDevolverAlvaraQuandoAtivo() {
        AlvaraEmbutido atual = Exemplos.alvaraEmbutido(false);
        obra.setAlvara(atual);

        AlvaraDTO dto = servico.buscar(obra.getId());

        assertThat(dto.id()).isEqualTo(atual.getId());
        assertThat(dto.obraId()).isEqualTo(obra.getId());
    }

    @Test
    @DisplayName("excluir: obra sem alvará gera 404")
    void deveLancarNaoEncontradoQuandoExcluiSemAlvara() {
        assertThatThrownBy(() -> servico.excluir(obra.getId())).isInstanceOf(EntidadeNaoEncontradaException.class);
        verifyNoInteractions(publicador);
    }
}
