package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.AlocacaoDocumento;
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
import br.ufg.inf.canteiro.comum.dominio.SituacaoAlvara;
import br.ufg.inf.canteiro.comum.dominio.StatusEtapa;
import br.ufg.inf.canteiro.comum.dominio.StatusObra;
import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.dto.RegistroSincronizavel;
import br.ufg.inf.canteiro.comum.dto.ResumoObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ObraServicoTest {

    @Mock
    private ObraRepositorio obras;
    @Mock
    private EtapaRepositorio etapas;
    @Mock
    private OcorrenciaRepositorio ocorrencias;
    @Mock
    private ConsumoRepositorio consumos;
    @Mock
    private AlocacaoRepositorio alocacoes;
    @Mock
    private PublicadorEventos publicador;

    private ObraServico servico;

    @BeforeEach
    void preparar() {
        ExclusaoEmCascata cascata = new ExclusaoEmCascata(obras, etapas, ocorrencias, consumos, alocacoes, publicador);
        servico = new ObraServico(obras, etapas, ocorrencias, consumos, alocacoes, cascata, publicador,
                Exemplos.RELOGIO);
    }

    @Test
    @DisplayName("criar: gera id, carimbos do servidor (truncados em ms), status PLANEJADA e publica CREATE")
    void deveCriarComPadroesDoServidorQuandoDadosValidos() {
        ObraDTO criada = servico.criar(Exemplos.obraDTO(null, null));

        assertThat(criada.id()).isNotBlank();
        assertThat(criada.criadoEm()).isEqualTo(Exemplos.AGORA);
        assertThat(criada.atualizadoEm()).isEqualTo(Exemplos.AGORA);
        assertThat(criada.status()).isEqualTo(StatusObra.PLANEJADA);
        ArgumentCaptor<ObraDocumento> doc = ArgumentCaptor.forClass(ObraDocumento.class);
        verify(obras).insert(doc.capture());
        assertThat(doc.getValue().getId()).isEqualTo(criada.id());
        assertThat(doc.getValue().getAlvara()).isNull();
        verify(publicador).publicar(TipoOperacao.CREATE, criada);
    }

    @Test
    @DisplayName("criar: mantém o id UUID enviado pelo cliente")
    void deveManterIdDoClienteQuandoForUuid() {
        String id = Exemplos.id();

        ObraDTO criada = servico.criar(Exemplos.obraDTO(id, StatusObra.EM_ANDAMENTO));

        assertThat(criada.id()).isEqualTo(id);
        assertThat(criada.status()).isEqualTo(StatusObra.EM_ANDAMENTO);
    }

    @Test
    @DisplayName("criar: campos inválidos lançam ValidacaoException sem gravar nem publicar")
    void deveRejeitarSemGravarQuandoCamposInvalidos() {
        ObraDTO invalida = new ObraDTO("nao-e-uuid", null, null, false, "AB", "Rua 1", "Goiânia", "XX", null,
                LocalDate.of(2026, 5, 1), LocalDate.of(2026, 1, 1), null);

        assertThatThrownBy(() -> servico.criar(invalida))
                .isInstanceOfSatisfying(ValidacaoException.class, e -> assertThat(e.getErros())
                        .containsKeys("id", "nome", "uf", "dataPrevistaFim"));
        verify(obras, never()).insert(any(ObraDocumento.class));
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("buscar: obra inexistente ou excluída lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoObraNaoExiste() {
        when(obras.findByIdAndExcluidoFalse("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.buscar("x")).isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("listar: escolhe a consulta conforme os filtros informados")
    void deveUsarConsultaCombinadaQuandoStatusENomeInformados() {
        ObraDocumento doc = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        when(obras.findByExcluidoFalseAndStatusAndNomeContainingIgnoreCaseOrderByNomeAsc(StatusObra.EM_ANDAMENTO,
                "ipê")).thenReturn(List.of(doc));

        List<ObraDTO> lista = servico.listar(StatusObra.EM_ANDAMENTO, "  ipê ");

        assertThat(lista).extracting(ObraDTO::id).containsExactly(doc.getId());
    }

    @Test
    @DisplayName("listar: sem filtros usa a consulta de todas as obras ativas")
    void deveListarTodasQuandoSemFiltros() {
        when(obras.findByExcluidoFalseOrderByNomeAsc()).thenReturn(List.of());

        assertThat(servico.listar(null, " ")).isEmpty();
        verify(obras).findByExcluidoFalseOrderByNomeAsc();
    }

    @Test
    @DisplayName("listar: só status ou só nome usam as consultas específicas")
    void deveUsarConsultaEspecificaQuandoUmFiltroInformado() {
        when(obras.findByExcluidoFalseAndStatusOrderByNomeAsc(StatusObra.PARALISADA)).thenReturn(List.of());
        when(obras.findByExcluidoFalseAndNomeContainingIgnoreCaseOrderByNomeAsc("Ipê")).thenReturn(List.of());

        servico.listar(StatusObra.PARALISADA, null);
        servico.listar(null, "Ipê");

        verify(obras).findByExcluidoFalseAndStatusOrderByNomeAsc(StatusObra.PARALISADA);
        verify(obras).findByExcluidoFalseAndNomeContainingIgnoreCaseOrderByNomeAsc("Ipê");
    }

    @Test
    @DisplayName("atualizar: transição PLANEJADA → EM_ANDAMENTO é aceita, preserva criadoEm e o alvará")
    void deveAtualizarQuandoTransicaoPermitida() {
        ObraDocumento atual = Exemplos.obraDoc(StatusObra.PLANEJADA);
        atual.setAlvara(Exemplos.alvaraEmbutido(false));
        when(obras.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(atual.getId())).thenReturn(List.of());

        ObraDTO atualizada = servico.atualizar(atual.getId(), Exemplos.obraDTO(null, StatusObra.EM_ANDAMENTO));

        assertThat(atualizada.status()).isEqualTo(StatusObra.EM_ANDAMENTO);
        assertThat(atualizada.criadoEm()).isEqualTo(Exemplos.ANTES);
        assertThat(atualizada.atualizadoEm()).isEqualTo(Exemplos.AGORA);
        ArgumentCaptor<ObraDocumento> doc = ArgumentCaptor.forClass(ObraDocumento.class);
        verify(obras).save(doc.capture());
        assertThat(doc.getValue().getAlvara()).isSameAs(atual.getAlvara());
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizada);
    }

    @Test
    @DisplayName("atualizar: sem status no corpo mantém o status atual sem consultar etapas")
    void deveManterStatusQuandoCorpoSemStatus() {
        ObraDocumento atual = Exemplos.obraDoc(StatusObra.PARALISADA);
        when(obras.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));

        ObraDTO atualizada = servico.atualizar(atual.getId(), Exemplos.obraDTO(null, null));

        assertThat(atualizada.status()).isEqualTo(StatusObra.PARALISADA);
        verifyNoInteractions(etapas);
    }

    @Test
    @DisplayName("atualizar: transição PLANEJADA → CONCLUIDA é rejeitada com RegraDeNegocioException")
    void deveRejeitarQuandoTransicaoNaoPermitida() {
        ObraDocumento atual = Exemplos.obraDoc(StatusObra.PLANEJADA);
        when(obras.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(atual.getId())).thenReturn(List.of());

        assertThatThrownBy(() -> servico.atualizar(atual.getId(), Exemplos.obraDTO(null, StatusObra.CONCLUIDA)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Planejada");
        verify(obras, never()).save(any());
        verifyNoInteractions(publicador);
    }

    @Test
    @DisplayName("atualizar: concluir a obra com etapa pendente é rejeitado")
    void deveRejeitarConclusaoQuandoHaEtapaPendente() {
        ObraDocumento atual = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        when(obras.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(atual.getId())).thenReturn(List.of(
                Exemplos.etapaDoc(atual.getId(), 1, 100), Exemplos.etapaDoc(atual.getId(), 2, 60)));

        assertThatThrownBy(() -> servico.atualizar(atual.getId(), Exemplos.obraDTO(null, StatusObra.CONCLUIDA)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("todas as etapas");
    }

    @Test
    @DisplayName("atualizar: concluir a obra com todas as etapas concluídas é aceito")
    void deveConcluirQuandoTodasEtapasConcluidas() {
        ObraDocumento atual = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        when(obras.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(atual.getId())).thenReturn(List.of(
                Exemplos.etapaDoc(atual.getId(), 1, 100), Exemplos.etapaDoc(atual.getId(), 2, 100)));

        ObraDTO concluida = servico.atualizar(atual.getId(), Exemplos.obraDTO(null, StatusObra.CONCLUIDA));

        assertThat(concluida.status()).isEqualTo(StatusObra.CONCLUIDA);
    }

    @Test
    @DisplayName("excluir: cascata marca alvará, etapas, ocorrências, consumos e alocações, com um DELETE por registro")
    void deveExcluirEmCascataQuandoObraTemDependentes() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        obra.setAlvara(Exemplos.alvaraEmbutido(false));
        EtapaDocumento etapa = Exemplos.etapaDoc(obra.getId(), 1, 50);
        OcorrenciaDocumento ocorrencia = Exemplos.ocorrenciaDoc(etapa.getId(), 2);
        ConsumoDocumento consumo = Exemplos.consumoDoc(Exemplos.id(), etapa.getId(), "10", "35.90");
        AlocacaoDocumento alocacao = Exemplos.alocacaoDoc(Exemplos.id(), obra.getId(), LocalDate.of(2026, 2, 1),
                null);
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of(etapa));
        when(ocorrencias.findByEtapaIdAndExcluidoFalseOrderByDataHoraDesc(etapa.getId()))
                .thenReturn(List.of(ocorrencia));
        when(consumos.findByEtapaIdAndExcluidoFalseOrderByDataDesc(etapa.getId())).thenReturn(List.of(consumo));
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(List.of(alocacao));

        servico.excluir(obra.getId());

        assertThat(List.of(obra, etapa, ocorrencia, consumo, alocacao)).allSatisfy(d -> {
            assertThat(d.isExcluido()).isTrue();
            assertThat(d.getAtualizadoEm()).isEqualTo(Exemplos.AGORA);
        });
        assertThat(obra.getAlvara()).isNotNull();
        assertThat(obra.getAlvara().isExcluido()).isTrue();
        assertThat(obra.getAlvara().getAtualizadoEm()).isEqualTo(Exemplos.AGORA);
        verify(obras).save(obra);

        ArgumentCaptor<RegistroSincronizavel> dtos = ArgumentCaptor.forClass(RegistroSincronizavel.class);
        verify(publicador, times(6)).publicar(eq(TipoOperacao.DELETE), dtos.capture());
        assertThat(dtos.getAllValues()).allMatch(RegistroSincronizavel::excluido)
                .extracting(d -> d.getClass().getSimpleName())
                .containsExactly("OcorrenciaDTO", "ConsumoDTO", "EtapaDTO", "AlocacaoDTO", "AlvaraDTO", "ObraDTO");
    }

    @Test
    @DisplayName("excluir: obra sem alvará não publica DELETE de alvará; alvará já excluído também não")
    void deveIgnorarAlvaraQuandoAusenteOuJaExcluido() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.PLANEJADA);
        obra.setAlvara(Exemplos.alvaraEmbutido(true));
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of());
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(List.of());

        servico.excluir(obra.getId());

        assertThat(obra.getAlvara().getAtualizadoEm()).isEqualTo(Exemplos.ANTES);
        verify(publicador).publicar(eq(TipoOperacao.DELETE), any(ObraDTO.class));
        verify(publicador, never()).publicar(any(), any(AlvaraDTO.class));
    }

    @Test
    @DisplayName("excluir: publica o evento só depois de gravar")
    void devePublicarDepoisDeGravarQuandoExclui() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.PLANEJADA);
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of());
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(List.of());

        servico.excluir(obra.getId());

        InOrder ordem = inOrder(obras, publicador);
        ordem.verify(obras).save(obra);
        ordem.verify(publicador).publicar(eq(TipoOperacao.DELETE), any(ObraDTO.class));
    }

    @Test
    @DisplayName("resumo: agrega etapas, ocorrências, consumos, alocações e alvará com CalculadoraResumoObra")
    void deveCalcularResumoQuandoObraTemDados() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        obra.setAlvara(Exemplos.alvaraEmbutido(false));
        EtapaDocumento e1 = Exemplos.etapaDoc(obra.getId(), 1, 100);
        EtapaDocumento e2 = Exemplos.etapaDoc(obra.getId(), 2, 40);
        List<String> ids = List.of(e1.getId(), e2.getId());
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of(e1, e2));
        when(ocorrencias.findByEtapaIdInAndExcluidoFalse(ids)).thenReturn(List.of(
                Exemplos.ocorrenciaDoc(e1.getId(), 3), Exemplos.ocorrenciaDoc(e2.getId(), 2)));
        when(consumos.findByEtapaIdInAndExcluidoFalse(ids)).thenReturn(List.of(
                Exemplos.consumoDoc(Exemplos.id(), e1.getId(), "12.500", "35.90")));
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(List.of(
                Exemplos.alocacaoDoc(Exemplos.id(), obra.getId(), LocalDate.of(2026, 2, 1), null)));

        ResumoObraDTO resumo = servico.resumo(obra.getId());

        assertThat(resumo.percentualGeral()).isEqualTo(70);
        assertThat(resumo.etapasPorStatus()).containsEntry(StatusEtapa.CONCLUIDA, 1)
                .containsEntry(StatusEtapa.EM_ANDAMENTO, 1);
        assertThat(resumo.diasDeImpacto()).isEqualTo(5);
        assertThat(resumo.dataPrevistaAjustada()).isEqualTo(LocalDate.of(2027, 7, 5));
        assertThat(resumo.custoMateriais()).isEqualByComparingTo(new BigDecimal("448.75"));
        assertThat(resumo.funcionariosAlocadosHoje()).isEqualTo(1);
        assertThat(resumo.situacaoAlvara()).isEqualTo(SituacaoAlvara.VIGENTE);
    }

    @Test
    @DisplayName("resumo: alvará excluído conta como SEM_ALVARA")
    void deveIndicarSemAlvaraQuandoAlvaraExcluido() {
        ObraDocumento obra = Exemplos.obraDoc(StatusObra.EM_ANDAMENTO);
        obra.setAlvara(Exemplos.alvaraEmbutido(true));
        when(obras.findByIdAndExcluidoFalse(obra.getId())).thenReturn(Optional.of(obra));
        when(etapas.findByObraIdAndExcluidoFalseOrderByOrdemAsc(obra.getId())).thenReturn(List.of());
        when(ocorrencias.findByEtapaIdInAndExcluidoFalse(anyList())).thenReturn(List.<OcorrenciaDocumento>of());
        when(consumos.findByEtapaIdInAndExcluidoFalse(anyList())).thenReturn(List.<ConsumoDocumento>of());
        when(alocacoes.findByObraIdAndExcluidoFalseOrderByDataInicioAsc(obra.getId())).thenReturn(List.of());

        ResumoObraDTO resumo = servico.resumo(obra.getId());

        assertThat(resumo.situacaoAlvara()).isEqualTo(SituacaoAlvara.SEM_ALVARA);
        assertThat(resumo.percentualGeral()).isZero();
    }
}
