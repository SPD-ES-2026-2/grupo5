package br.ufg.inf.canteiro.comum.sincronizacao;

import br.ufg.inf.canteiro.comum.evento.Origem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class AplicadorTest {

    @Test
    @DisplayName("close padrão não faz nada e o aplicador devolve o resultado da implementação")
    void deveUsarCloseVazioQuandoImplementacaoNaoSobrescreve() {
        Aplicador aplicador = new Aplicador() {
            @Override
            public Origem banco() {
                return Origem.BD1;
            }

            @Override
            public ResultadoAplicacao aplicar(br.ufg.inf.canteiro.comum.evento.EventoSincronizacao evento) {
                return ResultadoAplicacao.APLICADO;
            }
        };

        assertThatCode(aplicador::close).doesNotThrowAnyException();
        assertThat(aplicador.aplicar(null)).isEqualTo(ResultadoAplicacao.APLICADO);
        assertThat(aplicador.banco()).isEqualTo(Origem.BD1);
    }
}
