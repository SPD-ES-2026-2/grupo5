package br.ufg.inf.canteiro.integrador;

import br.ufg.inf.canteiro.comum.evento.Origem;
import br.ufg.inf.canteiro.comum.sincronizacao.Aplicador;
import br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CarregadorAplicadoresTest {

    private static ProvedorAplicador provedor(AplicadorFalso aplicador) {
        return new ProvedorAplicador() {
            @Override
            public Origem banco() {
                return aplicador.banco();
            }

            @Override
            public Aplicador criar(Properties propriedades) {
                return aplicador;
            }
        };
    }

    @Test
    @DisplayName("cria um aplicador por banco a partir dos provedores")
    void deveMapearPorBancoQuandoProvedoresInformados() {
        AplicadorFalso sqlite = new AplicadorFalso(Origem.BD1);
        AplicadorFalso mongo = new AplicadorFalso(Origem.BD2);

        Map<Origem, Aplicador> aplicadores = CarregadorAplicadores.carregar(
                List.of(provedor(sqlite), provedor(mongo)), new Properties());

        assertThat(aplicadores).containsEntry(Origem.BD1, sqlite).containsEntry(Origem.BD2, mongo);
    }

    @Test
    @DisplayName("recusa dois provedores para o mesmo banco e fecha o que já tinha criado")
    void deveRecusarQuandoDoisProvedoresParaMesmoBanco() {
        AplicadorFalso primeiro = new AplicadorFalso(Origem.BD2);

        assertThatThrownBy(() -> CarregadorAplicadores.carregar(
                List.of(provedor(primeiro), provedor(new AplicadorFalso(Origem.BD2))), new Properties()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("BD2");
        assertThat(primeiro.fechado).isTrue();
    }

    @Test
    @DisplayName("sem nenhum provedor no classpath, devolve mapa vazio")
    void deveDevolverVazioQuandoNenhumProvedorNoClasspath() {
        assertThat(CarregadorAplicadores.carregar(new Properties())).isEmpty();
    }

    @Test
    @DisplayName("fechar ignora erros de um aplicador e fecha os demais")
    void deveFecharTodosQuandoUmFalha() {
        AplicadorFalso mongo = new AplicadorFalso(Origem.BD2);
        AplicadorFalso quebrado = new AplicadorFalso(Origem.BD1) {
            @Override
            public void close() {
                throw new IllegalStateException("já fechado");
            }
        };

        CarregadorAplicadores.fechar(Map.of(Origem.BD1, quebrado, Origem.BD2, mongo));

        assertThat(mongo.fechado).isTrue();
    }
}
