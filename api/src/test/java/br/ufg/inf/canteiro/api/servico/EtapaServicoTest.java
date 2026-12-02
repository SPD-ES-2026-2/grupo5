package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.ObraDocumento;
import br.ufg.inf.canteiro.api.documento.OcorrenciaDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.AlocacaoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.ObraRepositorio;
import br.ufg.inf.canteiro.api.repositorio.OcorrenciaRepositorio;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtapaServicoTest {

    @Mock
    private EtapaRepositorio etapas;
    @Mock
    private ObraRepositorio obras;
    @Mock
    private OcorrenciaRepositorio ocorrencias;
    @Mock
    private ConsumoRepositorio consumos;
    @Mock
    private AlocacaoRepositorio alocacoes;
    @Mock
    private PublicadorEventos publicador;

    private EtapaServico servico;
    private ObraDocumento obra;

    @BeforeEach
    void preparar() {
        ExclusaoEmCascata cascata = new ExclusaoEmCascata(obras, etapas, ocorrencias, consumos, alocacoes, publicador);
        servico = new EtapaServico(etapas, obras, cascata, publicador, Exemplos.RELOGIO);
        obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
    }

    @ParameterizedTest(name = "{0}% → {1}")
    @CsvSource({"0, NAO_INICIADA", "1, EM_ANDAMENTO", "99, EM_ANDAMENTO", "100, CONCLUIDA"})
    @DisplayName("criar: o status é derivado do percentual concluído")
    void deveDerivarStatusQuandoCriaEtapa(int percentual, StatusEtapa esperado) {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of());

        EtapaDTO criada = servico.criar(obra.getId(), Exemplos.etapaDTO(null, 1, percentual));

        assertThat(criada.status()).isEqualTo(esperado);
        assertThat(criada.obraId()).isEqualTo(obra.getId());
        verify(etapas).insert(any(EtapaDocumento.class));
        verify(publicador).publicar(TipoOperacao.CREATE, criada);
    }

    @Test
    @DisplayName("criar: ordem já usada por outra etapa ativa da obra gera RegraDeNegocioException")
    void deveRejeitarQuandoOrdemDuplicada() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId()))
                .thenReturn(List.of(Exemplos.etapaDoc(obra.getId(), 1, 0)));

        assertThatThrownBy(() -> servico.criar(obra.getId(), Exemplos.etapaDTO(null, 1, 0)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("ordem 1");
        verify(etapas, never()).insert(any(EtapaDocumento.class));
    }

    @Test
    @DisplayName("criar: datas fora do período da obra geram ValidacaoException")
    void deveRejeitarQuandoDatasForaDaObra() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        EtapaDTO fora = new EtapaDTO(null, null, null, false, null, "Acabamento", 9, LocalDate.of(2025, 12, 1),
                LocalDate.of(2027, 8, 1), 0, null);

        assertThatThrownBy(() -> servico.criar(obra.getId(), fora))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsKeys("dataInicioPrevista", "dataFimPrevista"));
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("criar: obra inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoObraInexistente() {
        when(obras.findByIdAndExcluidoFalse("sem-obra")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar("sem-obra", Exemplos.etapaDTO(null, 1, 0)))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("atualizar: recalcula o status, mantém obra e criadoEm e aceita manter a própria ordem")
    void deveRecalcularStatusQuandoAtualizaPercentual() {
        EtapaDocumento atual = Exemplos.etapaDoc(obra.getId(), 2, 30);
        when(etapas.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of(atual));

        EtapaDTO atualizada = servico.atualizar(atual.getId(), Exemplos.etapaDTO("outra-obra", 2, 100));

        assertThat(atualizada.status()).isEqualTo(StatusEtapa.CONCLUIDA);
        assertThat(atualizada.obraId()).isEqualTo(obra.getId());
        assertThat(atualizada.criadoEm()).isEqualTo(Exemplos.ANTES);
        assertThat(atualizada.atualizadoEm()).isEqualTo(Exemplos.AGORA);
        verify(etapas).save(any(EtapaDocumento.class));
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizada);
    }

    @Test
    @DisplayName("excluir: cascata marca ocorrências e consumos da etapa e publica um DELETE para cada")
    void deveExcluirOcorrenciasEConsumosQuandoExcluiEtapa() {
        EtapaDocumento etapa = Exemplos.etapaDoc(obra.getId(), 1, 50);
        OcorrenciaDocumento o1 = Exemplos.ocorrenciaDoc(etapa.getId(), 1);
        OcorrenciaDocumento o2 = Exemplos.ocorrenciaDoc(etapa.getId(), 0);
        ConsumoDocumento c1 = Exemplos.consumoDoc(Exemplos.id(), etapa.getId(), "3", "120.00");
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        when(ocorrencias.findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(etapa.getId())).thenReturn(List.of(o1, o2));
        when(consumos.findByEtapaIdAndExcluidoFalseOrderByDataDesc(etapa.getId())).thenReturn(List.of(c1));

        servico.excluir(etapa.getId());

        assertThat(List.of(etapa, o1, o2, c1)).allSatisfy(d -> assertThat(d.isExcluido()).isTrue());
        ArgumentCaptor<RegistroSincronizavel> dtos = ArgumentCaptor.forClass(RegistroSincronizavel.class);
        verify(publicador, times(4)).publicar(eq(TipoOperacao.DELETE), dtos.capture());
        assertThat(dtos.getAllValues().getLast()).isInstanceOf(EtapaDTO.class);
        verifyNoInteractions(alocacoes);
    }

    @Test
    @DisplayName("listarPorObra: exige a obra e devolve as etapas pela ordem")
    void deveListarEtapasQuandoObraExiste() {
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of(
                Exemplos.etapaDoc(obra.getId(), 1, 100), Exemplos.etapaDoc(obra.getId(), 2, 10)));

        assertThat(servico.listarPorObra(obra.getId())).extracting(EtapaDTO::ordem).containsExactly(1, 2);
    }

    @Test
    @DisplayName("buscar: etapa inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoEtapaInexistente() {
        when(etapas.findByIdAndExcluidoFalse("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.buscar("x")).isInstanceOf(EntidadeNaoEncontradaException.class);
    }
}
