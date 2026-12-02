package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.Exemplos;
import br.ufg.inf.canteiro.api.documento.MaterialDocumento;
import br.ufg.inf.canteiro.api.evento.PublicadorEventos;
import br.ufg.inf.canteiro.api.repositorio.ConsumoRepositorio;
import br.ufg.inf.canteiro.api.repositorio.MaterialRepositorio;
import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaterialServicoTest {

    @Mock
    private MaterialRepositorio materiais;
    @Mock
    private ConsumoRepositorio consumos;
    @Mock
    private PublicadorEventos publicador;

    private MaterialServico servico;

    @BeforeEach
    void preparar() {
        servico = new MaterialServico(materiais, consumos, publicador, Exemplos.RELOGIO);
    }

    @Test
    @DisplayName("criar: nome+unidade livres é gravado e publica CREATE")
    void deveCriarQuandoNomeEUnidadeLivres() {
        when(materiais.findByExcluidoFalseOrderByNomeAsc())
                .thenReturn(List.of(Exemplos.materialDoc("Cimento CP-II 50 kg", Unidade.KG, "0.80")));

        MaterialDTO criado = servico.criar(Exemplos.materialDTO("Cimento CP-II 50 kg", Unidade.SACO, "35.90"));

        verify(materiais).insert(any(MaterialDocumento.class));
        verify(publicador).publicar(TipoOperacao.CREATE, criado);
    }

    @Test
    @DisplayName("criar: mesmo nome (sem diferenciar maiúsculas/espaços) e mesma unidade gera RegraDeNegocioException")
    void deveRejeitarQuandoNomeEUnidadeDuplicados() {
        when(materiais.findByExcluidoFalseOrderByNomeAsc())
                .thenReturn(List.of(Exemplos.materialDoc("Cimento  cp-ii 50 KG", Unidade.SACO, "35.90")));

        assertThatThrownBy(() -> servico.criar(Exemplos.materialDTO("Cimento CP-II 50 kg", Unidade.SACO, "36.00")))
                .isInstanceOf(RegraDeNegocioException.class);
        verify(materiais, never()).insert(any(MaterialDocumento.class));
    }

    @Test
    @DisplayName("atualizar: reajuste de custo do próprio material não conta como duplicidade")
    void deveReajustarCustoQuandoAtualiza() {
        MaterialDocumento atual = Exemplos.materialDoc("Areia média lavada", Unidade.M3, "140.00");
        when(materiais.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(materiais.findByExcluidoFalseOrderByNomeAsc()).thenReturn(List.of(atual));

        MaterialDTO atualizado = servico.atualizar(atual.getId(),
                Exemplos.materialDTO("Areia média lavada", Unidade.M3, "150.00"));

        assertThat(atualizado.custoUnitario()).isEqualByComparingTo("150.00");
        verify(publicador).publicar(TipoOperacao.UPDATE, atualizado);
    }

    @Test
    @DisplayName("excluir: material com consumos ativos não pode ser excluído")
    void deveRejeitarExclusaoQuandoHaConsumos() {
        MaterialDocumento atual = Exemplos.materialDoc("Brita 1", Unidade.M3, "120.00");
        when(materiais.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(consumos.existsByMaterialIdAndExcluidoFalse(atual.getId())).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(atual.getId())).isInstanceOf(RegraDeNegocioException.class);
        assertThat(atual.isExcluido()).isFalse();
    }

    @Test
    @DisplayName("excluir: sem consumos, marca excluído e publica DELETE")
    void deveExcluirQuandoSemConsumos() {
        MaterialDocumento atual = Exemplos.materialDoc("Brita 1", Unidade.M3, "120.00");
        when(materiais.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));

        servico.excluir(atual.getId());

        assertThat(atual.isExcluido()).isTrue();
        verify(publicador).publicar(eq(TipoOperacao.DELETE), any(MaterialDTO.class));
    }

    @Test
    @DisplayName("buscar e listar: devolvem DTOs; material inexistente gera 404")
    void deveBuscarEListarQuandoExistem() {
        MaterialDocumento atual = Exemplos.materialDoc("Brita 1", Unidade.M3, "120.00");
        when(materiais.findByIdAndExcluidoFalse(atual.getId())).thenReturn(Optional.of(atual));
        when(materiais.findByIdAndExcluidoFalse("x")).thenReturn(Optional.empty());
        when(materiais.findByExcluidoFalseOrderByNomeAsc()).thenReturn(List.of(atual));

        assertThat(servico.buscar(atual.getId()).nome()).isEqualTo("Brita 1");
        assertThat(servico.listar()).hasSize(1);
        assertThatThrownBy(() -> servico.buscar("x")).isInstanceOf(EntidadeNaoEncontradaException.class);
    }
}
