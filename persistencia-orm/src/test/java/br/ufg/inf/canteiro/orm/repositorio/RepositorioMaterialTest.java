package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dominio.Unidade;
import br.ufg.inf.canteiro.comum.dto.ConsumoDTO;
import br.ufg.inf.canteiro.comum.dto.MaterialDTO;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static br.ufg.inf.canteiro.orm.Exemplos.comCusto;
import static br.ufg.inf.canteiro.orm.Exemplos.consumo;
import static br.ufg.inf.canteiro.orm.Exemplos.material;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioMaterialTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        MaterialDTO salvo = novoMaterial();

        assertThat(repos.materiais().buscarPorId(salvo.id())).contains(salvo);
        assertThat(repos.materiais().listar()).containsExactly(salvo);

        MaterialDTO reajustado = repos.materiais().atualizar(comCusto(salvo, "38.50"));
        assertThat(repos.materiais().buscarPorId(salvo.id())).map(MaterialDTO::custoUnitario)
                .contains(new BigDecimal("38.50"));
        assertThat(reajustado.custoUnitario()).isEqualByComparingTo("38.5");

        repos.materiais().excluir(salvo.id());
        assertThat(repos.materiais().listar()).isEmpty();
    }

    @Test
    @DisplayName("listar ordena por nome")
    void deveOrdenarPorNomeQuandoLista() {
        repos.materiais().inserir(material("Tijolo 8 furos", Unidade.UN, "1.20"));
        repos.materiais().inserir(material("Areia média", Unidade.M3, "120.00"));

        assertThat(repos.materiais().listar()).extracting(MaterialDTO::nome)
                .containsExactly("Areia média", "Tijolo 8 furos");
    }

    @Test
    @DisplayName("mesmo nome normalizado e mesma unidade é rejeitado; outra unidade ou após excluir, aceito")
    void deveRejeitarDuplicadoQuandoNomeNormalizadoEUnidadeIguais() {
        MaterialDTO cimento = novoMaterial();

        assertThatThrownBy(() -> repos.materiais().inserir(material("cimento  cp-ii", Unidade.SACO, "30.00")))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatCode(() -> repos.materiais().inserir(material("Cimento CP-II", Unidade.KG, "0.70")))
                .doesNotThrowAnyException();

        repos.materiais().excluir(cimento.id());
        assertThatCode(() -> repos.materiais().inserir(material("Cimento CP-II", Unidade.SACO, "36.00")))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("excluir material com consumo lançado é proibido")
    void deveProibirExclusaoQuandoTemConsumo() {
        MaterialDTO cimento = novoMaterial();
        ConsumoDTO c = repos.consumos().inserir(consumo(cimento.id(), novaEtapa(novaObra().id(), 1).id(), "3"));

        assertThatThrownBy(() -> repos.materiais().excluir(cimento.id()))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("consumos");

        repos.consumos().excluir(c.id());
        assertThatCode(() -> repos.materiais().excluir(cimento.id())).doesNotThrowAnyException();
    }
}
