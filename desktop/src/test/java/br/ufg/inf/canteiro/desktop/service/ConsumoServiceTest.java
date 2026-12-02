package br.ufg.inf.canteiro.desktop.service;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.desktop.model.LinhaConsumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ConsumoService")
class ConsumoServiceTest extends CenarioDeTeste {

    private ConsumoService service;
    private MaterialService materiais;
    private EtapaDTO etapa;
    private MaterialDTO cimento;
    private MaterialDTO areia;

    @BeforeEach
    void criarService() {
        service = new ConsumoService(repos);
        materiais = new MaterialService(repos);
        ObraDTO obra = novaObra("Edifício Cerrado");
        etapa = novaEtapa(obra.id(), 1, 30);
        cimento = novoMaterial("Cimento CP-II", Unidade.SACO, "35.90");
        areia = novoMaterial("Areia média", Unidade.M3, "120.00");
    }

    private ConsumoDTO consumo(String id, MaterialDTO material, String quantidade) {
        return new ConsumoDTO(id, null, null, false, material.id(), etapa.id(), HOJE, new BigDecimal(quantidade),
                new BigDecimal("999.99"));
    }

    @Test
    @DisplayName("copia o custo unitário do material, ignorando o custo informado")
    void deveCopiarCustoDoMaterialQuandoLancar() {
        ConsumoDTO salvo = service.salvar(consumo(null, cimento, "10"));

        assertThat(salvo.custoUnitarioNaData()).isEqualByComparingTo("35.90");
    }

    @Test
    @DisplayName("reajustar o material não altera o custo de consumos já lançados")
    void deveManterCustoQuandoMaterialReajustado() {
        ConsumoDTO salvo = service.salvar(consumo(null, cimento, "10"));
        materiais.salvar(new MaterialDTO(cimento.id(), null, null, false, cimento.nome(), cimento.unidade(),
                new BigDecimal("42.00")));

        ConsumoDTO editado = service.salvar(consumo(salvo.id(), cimento, "12"));

        assertThat(editado.custoUnitarioNaData()).isEqualByComparingTo("35.90");
        assertThat(service.custoDaEtapa(etapa.id())).isEqualByComparingTo("430.80");
    }

    @Test
    @DisplayName("refaz o snapshot do custo quando o material é trocado na edição")
    void deveRefazerSnapshotQuandoTrocarMaterial() {
        ConsumoDTO salvo = service.salvar(consumo(null, cimento, "2"));

        ConsumoDTO trocado = service.salvar(consumo(salvo.id(), areia, "2"));

        assertThat(trocado.custoUnitarioNaData()).isEqualByComparingTo("120.00");
        assertThat(service.custoUnitarioAplicavel(salvo, areia)).isEqualByComparingTo("120.00");
        assertThat(service.custoUnitarioAplicavel(salvo, cimento)).isEqualByComparingTo("35.90");
        assertThat(service.custoUnitarioAplicavel(null, cimento)).isEqualByComparingTo("35.90");
    }

    @Test
    @DisplayName("lista os consumos da etapa com material, unidade e custo total")
    void deveListarComCustoTotalQuandoHaConsumos() {
        service.salvar(consumo(null, cimento, "10"));
        service.salvar(consumo(null, areia, "1.5"));

        List<LinhaConsumo> linhas = service.listarPorEtapa(etapa.id());

        assertThat(linhas).hasSize(2);
        assertThat(linhas).extracting(LinhaConsumo::nomeMaterial).containsExactlyInAnyOrder("Cimento CP-II",
                "Areia média");
        LinhaConsumo linhaAreia = linhas.stream().filter(l -> l.unidade() == Unidade.M3).findFirst().orElseThrow();
        assertThat(linhaAreia.custoTotal()).isEqualByComparingTo("180.00");
        assertThat(service.custoDaEtapa(etapa.id())).isEqualByComparingTo("539.00");
        assertThat(service.materiais()).hasSize(2);
    }

    @Test
    @DisplayName("calcula a prévia de custo (zero sem quantidade válida, HALF_EVEN em 2 casas)")
    void deveCalcularPreviaQuandoDigitarQuantidade() {
        assertThat(service.custoPrevisto(new BigDecimal("35.90"), null)).isEqualByComparingTo("0.00");
        assertThat(service.custoPrevisto(new BigDecimal("35.90"), BigDecimal.ZERO)).isEqualByComparingTo("0.00");
        assertThat(service.custoPrevisto(new BigDecimal("10.00"), new BigDecimal("0.125")))
                .isEqualByComparingTo("1.25");
        assertThat(service.custoPrevisto(new BigDecimal("35.90"), new BigDecimal("2.5")))
                .isEqualByComparingTo("89.75");
    }

    @Test
    @DisplayName("aponta o campo quantidade quando não é positiva")
    void deveApontarCampoQuandoQuantidadeNaoPositiva() {
        assertThatThrownBy(() -> service.salvar(consumo(null, cimento, "0")))
                .isInstanceOf(ValidacaoException.class)
                .satisfies(e -> assertThat(((ValidacaoException) e).getErros()).containsKey("quantidade"));
    }

    @Test
    @DisplayName("exclui o consumo e o custo da etapa volta a zero")
    void deveExcluirQuandoSolicitado() {
        ConsumoDTO salvo = service.salvar(consumo(null, cimento, "1"));

        service.excluir(salvo.id());

        assertThat(service.listarPorEtapa(etapa.id())).isEmpty();
        assertThat(service.custoDaEtapa(etapa.id())).isEqualByComparingTo("0");
        assertThat(ConsumoService.simbolo(Unidade.M3)).isEqualTo("m³");
        assertThat(ConsumoService.simbolo(null)).isEmpty();
    }
}
