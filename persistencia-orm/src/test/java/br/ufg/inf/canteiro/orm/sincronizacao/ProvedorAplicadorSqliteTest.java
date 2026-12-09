package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import br.ufg.inf.canteiro.orm.Banco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Properties;
import java.util.ServiceLoader;

import static org.assertj.core.api.Assertions.assertThat;

class ProvedorAplicadorSqliteTest {

    @TempDir
    Path pasta;

    @Test
    @DisplayName("é encontrado pelo ServiceLoader como aplicador do BD1")
    void deveSerEncontradoQuandoServiceLoaderProcura() {
        assertThat(ServiceLoader.load(ProvedorAplicador.class)).singleElement()
                .isInstanceOf(ProvedorAplicadorSqlite.class)
                .satisfies(p -> assertThat(p.banco()).isEqualTo(Origem.BD1));
    }

    @Test
    @DisplayName("abre o arquivo da propriedade canteiro.db.url e apaga avisos com mais de 7 dias")
    void deveAbrirBancoEApagarAvisosAntigosQuandoCria() {
        String url = "jdbc:sqlite:" + pasta.resolve("canteiro.sqlite");
        try (Banco banco = new Banco(url)) {
            RepositorioRecebimentos r = new RepositorioRecebimentos(banco);
            r.registrar("Obra", "antigo", false, Clock.systemUTC().instant().minus(Duration.ofDays(8)));
            r.registrar("Obra", "recente", false, Clock.systemUTC().instant());
        }
        Properties propriedades = new Properties();
        propriedades.setProperty(Banco.PROPRIEDADE_URL, url);

        try (Aplicador aplicador = new ProvedorAplicadorSqlite().criar(propriedades)) {
            assertThat(aplicador).isInstanceOf(AplicadorSqlite.class);
            assertThat(((AplicadorSqlite) aplicador).repositorios().recebimentos().contarDepoisDe(null))
                    .isEqualTo(1);
        }
    }
}
