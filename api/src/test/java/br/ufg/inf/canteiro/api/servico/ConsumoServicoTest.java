package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.ConsumoDocumento;
import br.ufg.inf.canteiro.api.documento.EtapaDocumento;
import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.EtapaRepositorio;
import br.ufg.inf.canteiro.api.repositorio.MaterialRepositorio;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class ConsumoServicoTest {

    @Mock
    private ConsumoRepositorio consumos;
    @Mock
    private EtapaRepositorio etapas;
    @Mock
    private MaterialRepositorio materiais;
    @Mock
    private PublicadorEventos publicador;

    private ConsumoServico servico;
    private EtapaDocumento etapa;
    private MaterialDocumento cimento;

    @BeforeEach
    void preparar() {
        servico = new ConsumoServico(consumos, etapas, materiais, publicador, Exemplos.RELOGIO);
        etapa = Exemplos.etapaDoc(Exemplos.id(), 1, 40);
        cimento = Exemplos.materialDoc("Cimento CP-II 50 kg", Unidade.SACO, "35.90");
    }

    @Test
    @DisplayName("criar: copia o custo unitário vigente do material (snapshot) e publica CREATE")
    void deveCopiarCustoDoMaterialQuandoCriaConsumo() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        when(materiais.findByIdAndExcluidoFalse(cimento.getId())).thenReturn(Optional.of(cimento));

        ConsumoDTO criado = servico.criar(etapa.getId(), Exemplos.consumoDTO(cimento.getId(), Exemplos.HOJE, "12.5"));

        assertThat(criado.custoUnitarioNaData()).isEqualByComparingTo("35.90");
        assertThat(criado.etapaId()).isEqualTo(etapa.getId());
        ArgumentCaptor<ConsumoDocumento> doc = ArgumentCaptor.forClass(ConsumoDocumento.class);
        verify(consumos).insert(doc.capture());
        assertThat(doc.getValue().getCustoUnitarioNaData()).isEqualByComparingTo("35.90");
        verify(publicador).publicar(TipoOperacao.CREATE, criado);
    }

    @Test
    @DisplayName("atualizar: mesmo material mantém o custo copiado, mesmo após reajuste do material")
    void deveManterSnapshotQuandoMaterialNaoMuda() {
        ConsumoDocumento atual = Exemplos.consumoDoc(cimento.getId(), etapa.getId(), "10", "32.00");
        cimento.setCustoUnitario(new BigDecimal("41.50"));
        when(consumos.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));

        ConsumoDTO atualizado = servico.atualizar(atual.getId(),
                Exemplos.consumoDTO(cimento.getId(), Exemplos.HOJE, "15"));

        assertThat(atualizado.custoUnitarioNaData()).isEqualByComparingTo("32.00");
        assertThat(atualizado.quantidade()).isEqualByComparingTo("15");
        verify(materiais, never()).findByIdAndExcluidoFalse(any());
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizado);
    }

    @Test
    @DisplayName("atualizar: trocar o material refaz a cópia do custo a partir do novo material")
    void deveRefazerSnapshotQuandoMaterialMuda() {
        ConsumoDocumento atual = Exemplos.consumoDoc(cimento.getId(), etapa.getId(), "10", "32.00");
        MaterialDocumento areia = Exemplos.materialDoc("Areia média lavada", Unidade.M3, "150.00");
        when(consumos.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(materiais.findByIdAndExcluidoFalse(areia.getId())).thenReturn(Optional.of(areia));

        ConsumoDTO atualizado = servico.atualizar(atual.getId(),
                Exemplos.consumoDTO(areia.getId(), Exemplos.HOJE, "2.5"));

        assertThat(atualizado.custoUnitarioNaData()).isEqualByComparingTo("150.00");
        assertThat(atualizado.etapaId()).isEqualTo(etapa.getId());
    }

    @Test
    @DisplayName("criar: material inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradoQuandoMaterialInexistente() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        String inexistente = Exemplos.id();
        when(materiais.findByIdAndExcluidoFalse(inexistente)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar(etapa.getId(),
                Exemplos.consumoDTO(inexistente, Exemplos.HOJE, "1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("criar: etapa inexistente gera EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoEtapaInexistente() {
        when(etapas.findByIdAndExcluidoFalse("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.criar("x", Exemplos.consumoDTO(cimento.getId(), Exemplos.HOJE, "1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        verifyNoInteractions(materiais);
    }

    @Test
    @DisplayName("criar: data futura e quantidade zero geram ValidacaoException")
    void deveRejeitarQuandoDataFuturaEQuantidadeZero() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        when(materiais.findByIdAndExcluidoFalse(cimento.getId())).thenReturn(Optional.of(cimento));

        assertThatThrownBy(() -> servico.criar(etapa.getId(),
                Exemplos.consumoDTO(cimento.getId(), Exemplos.HOJE.plusDays(1), "0")))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKeys("data", "quantidade"));
        verify(consumos, never()).insert(any(ConsumoDocumento.class));
    }

    @Test
    @DisplayName("criar: sem materialId gera ValidacaoException")
    void deveRejeitarQuandoSemMaterial() {
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));

        assertThatThrownBy(() -> servico.criar(etapa.getId(), Exemplos.consumoDTO(null, Exemplos.HOJE, "1")))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsKey("materialId"));
    }

    @Test
    @DisplayName("excluir e listar: exclusão lógica com DELETE; listagem exige a etapa")
    void deveExcluirLogicamenteEListarQuandoEtapaExiste() {
        ConsumoDocumento atual = Exemplos.consumoDoc(cimento.getId(), etapa.getId(), "10", "32.00");
        when(consumos.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(etapas.findByIdAndExcluidoFalse(etapa.getId())).thenReturn(Optional.of(etapa));
        when(consumos.findByEtapaIdAndExcluidoFalseOrderByDataDesc(etapa.getId())).thenReturn(List.of(atual));

        servico.excluir(atual.getId());
        List<ConsumoDTO> lista = servico.listarPorEtapa(etapa.getId());

        assertThat(atual.isExcluido()).isTrue();
        assertThat(lista).hasSize(1);
        verify(publicador).publicar(any(TipoOperacao.class), any(ConsumoDTO.class));
    }
}
