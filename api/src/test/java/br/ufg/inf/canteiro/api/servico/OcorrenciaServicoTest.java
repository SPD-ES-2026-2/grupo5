package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.OcorrenciaRepositorio;
import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;
import br.ufg.inf.canteiro.comum.dto.OcorrenciaDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OcorrenciaServicoTest {

    @Mock
    private OcorrenciaRepositorio ocorrencias;
    @Mock
    private EtapaRepositorio etapas;
    @Mock
    private PublicadorEventos publicador;

    private OcorrenciaServico servico;
    private EtapaDocumento etapa;

    @BeforeEach
    void preparar() {
        servico = new OcorrenciaServico(ocorrencias, etapas, publicador, Exemplos.RELOGIO);
        etapa = Exemplos.etapaDoc(Exemplos.id(), 1, 40);
    }

    @Test
    @DisplayName("criar: registra a ocorrência na etapa da rota e publica CREATE")
    void deveCriarQuandoDadosValidos() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));

        OcorrenciaDTO criada = servico.criar(etapa.getId(),
                Exemplos.ocorrenciaDTO(TipoOcorrencia.CHUVA, Gravidade.MEDIA));

        assertThat(criada.etapaId()).isEqualTo(etapa.getId());
        verify(ocorrencias).insert(any(OcorrenciaDocumento.class));
        verify(publicador).publicar(TipoOperacao.CREATE, criada);
    }

    @Test
    @DisplayName("criar: acidente com gravidade baixa gera ValidacaoException")
    void deveRejeitarQuandoAcidenteDeGravidadeBaixa() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));

        assertThatThrownBy(() -> servico.criar(etapa.getId(),
                Exemplos.ocorrenciaDTO(TipoOcorrencia.ACIDENTE, Gravidade.BAIXA)))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("gravidade"));
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("criar: etapa inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoEtapaInexistente() {
        when(etapas.findByIdAndExcluidoFalse("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar("x", Exemplos.ocorrenciaDTO(TipoOcorrencia.CHUVA, Gravidade.MEDIA)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("atualizar, excluir e listar: mantêm a etapa, excluem logicamente e filtram pela etapa")
    void deveAtualizarExcluirEListarQuandoOcorrenciaExiste() {
        OcorrenciaDocumento atual = Exemplos.ocorrenciaDoc(etapa.getId(), 1);
        when(ocorrencias.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        when(ocorrencias.findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(etapa.getId())).thenReturn(List.of(atual));

        OcorrenciaDTO atualizada = servico.atualizar(atual.getId(),
                Exemplos.ocorrenciaDTO(TipoOcorrencia.VISTORIA, Gravidade.BAIXA));
        servico.excluir(atual.getId());

        assertThat(atualizada.etapaId()).isEqualTo(etapa.getId());
        assertThat(atualizada.tipo()).isEqualTo(TipoOcorrencia.VISTORIA);
        assertThat(atual.isExcluido()).isTrue();
        assertThat(servico.listarPorEtapa(etapa.getId())).hasSize(1);
        assertThat(servico.buscar(atual.getId()).id()).isEqualTo(atual.getId());
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizada);
        verify(publicador).publicar(eq(TipoOperacao.DELETE), any(OcorrenciaDTO.class));
    }
}
