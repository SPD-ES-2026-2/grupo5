package br.ufg.inf.canteiro.odm;

import br.ufg.inf.canteiro.comum.evento.NomesEntidade;
import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.evento.TipoOperacao;
import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.FalhaAplicacaoException;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.ServiceLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Testes sem MongoDB: o driver só conecta na primeira operação. */
class ProvedorAplicadorMongoTest {

    private static Properties comUri(String uri) {
        Properties propriedades = new Properties();
        propriedades.setProperty(ProvedorAplicadorMongo.PROPRIEDADE_URI, uri);
        return propriedades;
    }

    @Test
    @DisplayName("é encontrado pelo ServiceLoader como aplicador do BD2")
    void deveSerEncontradoQuandoServiceLoaderProcura() {
        assertThat(ServiceLoader.load(ProvedorAplicador.class)).singleElement()
                .isInstanceOf(ProvedorAplicadorMongo.class)
                .satisfies(p -> assertThat(p.banco()).isEqualTo(Origem.BD2));
    }

    @Test
    @DisplayName("a URI vem da propriedade, depois da variável de ambiente, depois do padrão")
    void deveEscolherUriPorPrioridadeQuandoCria() {
        assertThat(ProvedorAplicadorMongo.uri(comUri("mongodb://a/x"), "mongodb://b/y")).isEqualTo("mongodb://a/x");
        assertThat(ProvedorAplicadorMongo.uri(new Properties(), "mongodb://b/y")).isEqualTo("mongodb://b/y");
        assertThat(ProvedorAplicadorMongo.uri(new Properties(), " ")).isEqualTo(ProvedorAplicadorMongo.URI_PADRAO);
    }

    @Test
    @DisplayName("cria o aplicador sem conectar e recusa eventos que não são do canteiro")
    void deveCriarSemConectarQuandoMongoForaDoAr() {
        try (Aplicador aplicador = new ProvedorAplicadorMongo().criar(comUri("mongodb://localhost:1"))) {
            assertThat(aplicador).isInstanceOf(AplicadorMongo.class);
            assertThat(aplicador.banco()).isEqualTo(Origem.BD2);
            EventoSincronizacao doEscritorio = EventoSincronizacao.criar(TipoOperacao.CREATE, Origem.BD2,
                    Exemplos.obra(), Exemplos.AGORA);
            assertThatThrownBy(() -> aplicador.aplicar(doEscritorio))
                    .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isFalse());
            EventoSincronizacao semId = new EventoSincronizacao("e-1", NomesEntidade.OBRA, TipoOperacao.CREATE,
                    Origem.BD1, "{}", Exemplos.AGORA, 1);
            assertThatThrownBy(() -> aplicador.aplicar(semId))
                    .isInstanceOfSatisfying(FalhaAplicacaoException.class, f -> assertThat(f.isRecuperavel()).isFalse());
            EventoSincronizacao ilegivel = new EventoSincronizacao("e-2", NomesEntidade.OBRA, TipoOperacao.CREATE,
                    Origem.BD1, "[", Exemplos.AGORA, 1);
            assertThatThrownBy(() -> aplicador.aplicar(ilegivel)).isInstanceOf(FalhaAplicacaoException.class);
        }
    }
}
