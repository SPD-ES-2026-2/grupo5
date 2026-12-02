package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.EtapaDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.Consumo;
import br.ufg.inf.canteiro.orm.modelo.Etapa;
import br.ufg.inf.canteiro.orm.modelo.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static br.ufg.inf.canteiro.orm.Exemplos.HOJE;
import static br.ufg.inf.canteiro.orm.Exemplos.comCusto;
import static br.ufg.inf.canteiro.orm.Exemplos.consumo;
import static br.ufg.inf.canteiro.orm.Exemplos.material;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioConsumoTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        MaterialDTO cimento = novoMaterial();
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        ConsumoDTO salvo = repos.consumos().inserir(consumo(cimento.id(), etapa.id(), "12.500"));

        assertThat(repos.consumos().buscarPorId(salvo.id())).contains(salvo);
        assertThat(repos.consumos().listar()).containsExactly(salvo);

        ConsumoDTO alterado = repos.consumos().atualizar(comQuantidade(salvo, cimento.id(), "10.000"));
        assertThat(repos.consumos().buscarPorId(salvo.id())).contains(alterado);

        repos.consumos().excluir(salvo.id());
        assertThat(repos.consumos().listar()).isEmpty();
    }

    @Test
    @DisplayName("custoUnitarioNaData é snapshot: reajustar o material não altera o consumo")
    void deveManterSnapshotQuandoMaterialEhReajustado() {
        MaterialDTO cimento = novoMaterial();
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        ConsumoDTO informado = new ConsumoDTO(null, null, null, false, cimento.id(), etapa.id(), HOJE,
                new BigDecimal("10"), new BigDecimal("999.99"));

        ConsumoDTO salvo = repos.consumos().inserir(informado);
        repos.materiais().atualizar(comCusto(cimento, "42.00"));
        ConsumoDTO atualizado = repos.consumos().atualizar(comQuantidade(salvo, cimento.id(), "11"));

        assertThat(salvo.custoUnitarioNaData()).isEqualTo(new BigDecimal("35.90"));
        assertThat(repos.consumos().buscarPorId(salvo.id())).map(ConsumoDTO::custoUnitarioNaData)
                .contains(new BigDecimal("35.90"));
        assertThat(atualizado.custoUnitarioNaData()).isEqualTo(new BigDecimal("35.90"));
    }

    @Test
    @DisplayName("trocar o material na atualização tira um novo snapshot do custo")
    void deveRefazerSnapshotQuandoMaterialMuda() {
        MaterialDTO cimento = novoMaterial();
        MaterialDTO areia = repos.materiais().inserir(material("Areia média", Unidade.M3, "120.00"));
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        ConsumoDTO salvo = repos.consumos().inserir(consumo(cimento.id(), etapa.id(), "2"));

        ConsumoDTO trocado = repos.consumos().atualizar(comQuantidade(salvo, areia.id(), "2"));

        assertThat(trocado.custoUnitarioNaData()).isEqualTo(new BigDecimal("120.00"));
    }

    @Test
    @DisplayName("listarPorEtapa e listarPorObra (junção com etapa) filtram corretamente")
    void deveFiltrarQuandoListaPorEtapaEPorObra() {
        MaterialDTO cimento = novoMaterial();
        ObraDTO obra = novaObra();
        EtapaDTO e1 = novaEtapa(obra.id(), 1);
        EtapaDTO e2 = novaEtapa(obra.id(), 2);
        EtapaDTO deOutraObra = novaEtapa(repos.obras().inserir(Exemplos.obra("Edifício Cerrado")).id(), 1);
        ConsumoDTO c1 = repos.consumos().inserir(consumo(cimento.id(), e1.id(), "1"));
        ConsumoDTO c2 = repos.consumos().inserir(consumo(cimento.id(), e2.id(), "2"));
        ConsumoDTO c3 = repos.consumos().inserir(consumo(cimento.id(), deOutraObra.id(), "3"));

        assertThat(repos.consumos().listarPorEtapa(e1.id())).containsExactly(c1);
        assertThat(repos.consumos().listarPorObra(obra.id())).containsExactlyInAnyOrder(c1, c2);
        assertThat(repos.consumos().listarPorMaterial(cimento.id())).containsExactlyInAnyOrder(c1, c2, c3);
    }

    @Test
    @DisplayName("N:M navegável dos dois lados: consumos do material e da etapa")
    void deveNavegarDosDoisLadosQuandoHaConsumos() {
        MaterialDTO cimento = novoMaterial();
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        ConsumoDTO c = repos.consumos().inserir(consumo(cimento.id(), etapa.id(), "1"));

        Material material = repos.materiais().buscarEntidadePorId(cimento.id()).orElseThrow();
        Etapa etapaEntidade = repos.etapas().buscarEntidadePorId(etapa.id()).orElseThrow();

        assertThat(material.getConsumos()).extracting(Consumo::getId).containsExactly(c.id());
        assertThat(etapaEntidade.getConsumos()).extracting(Consumo::getMaterialId).containsExactly(cimento.id());
    }

    @Test
    @DisplayName("data futura ou quantidade zero lançam ValidacaoException")
    void deveRejeitarQuandoDataFuturaOuQuantidadeZero() {
        MaterialDTO cimento = novoMaterial();
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);
        ConsumoDTO futuro = new ConsumoDTO(null, null, null, false, cimento.id(), etapa.id(), HOJE.plusDays(1),
                BigDecimal.ZERO, null);

        assertThatThrownBy(() -> repos.consumos().inserir(futuro))
                .isInstanceOfSatisfying(ValidacaoException.class,
                        e -> assertThat(e.getErros()).containsOnlyKeys("data", "quantidade"));
    }

    @Test
    @DisplayName("material ou etapa inexistente lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoReferenciaNaoExiste() {
        MaterialDTO cimento = novoMaterial();
        EtapaDTO etapa = novaEtapa(novaObra().id(), 1);

        assertThatThrownBy(() -> repos.consumos().inserir(consumo(Exemplos.id(), etapa.id(), "1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        assertThatThrownBy(() -> repos.consumos().inserir(consumo(cimento.id(), Exemplos.id(), "1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    private static ConsumoDTO comQuantidade(ConsumoDTO c, String materialId, String quantidade) {
        return new ConsumoDTO(c.id(), null, null, false, materialId, c.etapaId(), c.data(),
                new BigDecimal(quantidade), null);
    }
}
