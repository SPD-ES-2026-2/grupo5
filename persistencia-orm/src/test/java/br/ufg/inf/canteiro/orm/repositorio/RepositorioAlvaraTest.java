package br.ufg.inf.canteiro.orm.repositorio;

import br.ufg.inf.canteiro.comum.dto.AlvaraDTO;
import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.orm.Exemplos;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.mapper.AlvaraMapper;
import br.ufg.inf.canteiro.orm.modelo.Alvara;
import com.j256.ormlite.dao.Dao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static br.ufg.inf.canteiro.orm.Exemplos.alvara;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioAlvaraTest extends TesteComBanco {

    @Test
    @DisplayName("CRUD: inserir, buscar, listar, atualizar e excluir")
    void deveFazerCrudQuandoDadosValidos() {
        ObraDTO obra = novaObra();
        AlvaraDTO salvo = repos.alvaras().inserir(alvara(obra.id(), "ALV-2026/0042"));

        assertThat(repos.alvaras().buscarPorId(salvo.id())).contains(salvo);
        assertThat(repos.alvaras().buscarPorObra(obra.id())).contains(salvo);
        assertThat(repos.alvaras().listar()).containsExactly(salvo);

        AlvaraDTO alterado = repos.alvaras().atualizar(new AlvaraDTO(salvo.id(), null, null, false, obra.id(),
                "ALV-2026/0042-A", salvo.orgaoEmissor(), salvo.dataEmissao(), LocalDate.of(2028, 1, 1)));
        assertThat(repos.alvaras().buscarPorId(salvo.id())).map(AlvaraDTO::numero).contains("ALV-2026/0042-A");
        assertThat(alterado.dataValidade()).isEqualTo(LocalDate.of(2028, 1, 1));

        repos.alvaras().excluir(salvo.id());
        assertThat(repos.alvaras().listar()).isEmpty();
        assertThat(repos.alvaras().buscarPorObra(obra.id())).isEmpty();
    }

    @Test
    @DisplayName("segundo alvará ativo para a mesma obra é rejeitado (1:1)")
    void deveRejeitarSegundoAlvaraQuandoObraJaTemAtivo() {
        ObraDTO obra = novaObra();
        repos.alvaras().inserir(alvara(obra.id(), "ALV-1"));

        assertThatThrownBy(() -> repos.alvaras().inserir(alvara(obra.id(), "ALV-2")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("já possui um alvará ativo");
    }

    @Test
    @DisplayName("depois de excluir o alvará, um novo é aceito para a mesma obra")
    void deveAceitarNovoAlvaraQuandoAnteriorFoiExcluido() {
        ObraDTO obra = novaObra();
        AlvaraDTO primeiro = repos.alvaras().inserir(alvara(obra.id(), "ALV-1"));
        repos.alvaras().excluir(primeiro.id());

        AlvaraDTO segundo = repos.alvaras().inserir(alvara(obra.id(), "ALV-1"));

        assertThat(segundo.id()).isNotEqualTo(primeiro.id());
        assertThat(repos.alvaras().buscarPorObra(obra.id())).contains(segundo);
    }

    @Test
    @DisplayName("o índice parcial ux_alvara_obra barra o segundo ativo mesmo sem o repositório")
    void deveRecusarNoIndiceQuandoSegundoAtivoGravadoDireto() throws Exception {
        ObraDTO obra = novaObra();
        Dao<Alvara, String> dao = banco.dao(Alvara.class);
        Alvara primeiro = entidade(obra.id(), "ALV-1");
        dao.create(primeiro);

        assertThatThrownBy(() -> dao.create(entidade(obra.id(), "ALV-2")))
                .hasStackTraceContaining("UNIQUE constraint failed: alvara.obra_id");

        primeiro.setExcluido(true);
        dao.update(primeiro);
        assertThatCode(() -> dao.create(entidade(obra.id(), "ALV-1"))).doesNotThrowAnyException();
        assertThat(sqlCruValor("SELECT count(*) FROM alvara WHERE obra_id = '" + obra.id() + "'")).isEqualTo("2");
    }

    @Test
    @DisplayName("número repetido entre alvarás ativos é rejeitado; de alvará excluído, aceito")
    void deveRejeitarNumeroRepetidoQuandoOutroAtivoUsa() {
        ObraDTO obra1 = novaObra();
        ObraDTO obra2 = repos.obras().inserir(Exemplos.obra("Edifício Cerrado"));
        AlvaraDTO a1 = repos.alvaras().inserir(alvara(obra1.id(), "ALV-1"));

        assertThatThrownBy(() -> repos.alvaras().inserir(alvara(obra2.id(), "ALV-1")))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("ALV-1");

        repos.alvaras().excluir(a1.id());
        assertThatCode(() -> repos.alvaras().inserir(alvara(obra2.id(), "ALV-1"))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("salvarDaObra cria quando não há alvará e substitui mantendo o id quando há")
    void deveManterIdQuandoSubstituiAlvaraDaObra() {
        ObraDTO obra = novaObra();
        AlvaraDTO criado = repos.alvaras().salvarDaObra(alvara(obra.id(), "ALV-1"));

        AlvaraDTO substituido = repos.alvaras().salvarDaObra(alvara(obra.id(), "ALV-1-RENOVADO"));

        assertThat(substituido.id()).isEqualTo(criado.id());
        assertThat(substituido.numero()).isEqualTo("ALV-1-RENOVADO");
        assertThat(repos.alvaras().contar()).isEqualTo(1);
    }

    @Test
    @DisplayName("obra inexistente ou excluída lança EntidadeNaoEncontradaException")
    void deveLancarNaoEncontradaQuandoObraNaoExiste() {
        ObraDTO obra = novaObra();
        repos.obras().excluir(obra.id());

        assertThatThrownBy(() -> repos.alvaras().inserir(alvara(Exemplos.id(), "ALV-1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
        assertThatThrownBy(() -> repos.alvaras().inserir(alvara(obra.id(), "ALV-1")))
                .isInstanceOf(EntidadeNaoEncontradaException.class);
    }

    @Test
    @DisplayName("buscas por obra ou número nulos devolvem vazio")
    void deveDevolverVazioQuandoBuscaComNulo() {
        assertThat(repos.alvaras().buscarPorObra(null)).isEmpty();
        assertThat(repos.alvaras().buscarPorNumero(null)).isEmpty();
    }

    private static Alvara entidade(String obraId, String numero) {
        AlvaraDTO dto = alvara(obraId, numero);
        Alvara a = AlvaraMapper.paraEntidade(new AlvaraDTO(Exemplos.id(), AGORA, AGORA, false, dto.obraId(),
                dto.numero(), dto.orgaoEmissor(), dto.dataEmissao(), dto.dataValidade()));
        return a;
    }
}
