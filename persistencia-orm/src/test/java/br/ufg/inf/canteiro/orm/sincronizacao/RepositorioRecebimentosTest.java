package br.ufg.inf.canteiro.orm.sincronizacao;

import br.ufg.inf.canteiro.orm.TesteComBanco;
import br.ufg.inf.canteiro.orm.modelo.RecebimentoRemoto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static br.ufg.inf.canteiro.orm.Exemplos.AGORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepositorioRecebimentosTest extends TesteComBanco {

    private RepositorioRecebimentos recebimentos() {
        return repos.recebimentos();
    }

    @Test
    @DisplayName("lista e conta só o que chegou depois do instante, do mais antigo para o mais novo")
    void deveListarDepoisDoInstanteQuandoConsultado() {
        recebimentos().registrar("Obra", "o-1", false, AGORA);
        recebimentos().registrar("Etapa", "e-1", false, AGORA.plusSeconds(10));
        recebimentos().registrar("Etapa", "e-2", true, AGORA.plusSeconds(20));

        assertThat(recebimentos().listarDepoisDe(AGORA, 10)).extracting(RecebimentoRemoto::getRegistroId)
                .containsExactly("e-1", "e-2");
        assertThat(recebimentos().contarDepoisDe(AGORA)).isEqualTo(2);
        assertThat(recebimentos().contarDepoisDe(null)).isEqualTo(3);
        assertThat(recebimentos().listarDepoisDe(null, 1)).extracting(RecebimentoRemoto::getRegistroId)
                .containsExactly("o-1");
        assertThat(recebimentos().ultimoInstante()).isEqualTo(AGORA.plusSeconds(20));
    }

    @Test
    @DisplayName("sem recebimentos, o último instante é nulo")
    void deveDevolverNuloQuandoNuncaRecebeu() {
        assertThat(recebimentos().ultimoInstante()).isNull();
        assertThat(recebimentos().listarDepoisDe(null, 5)).isEmpty();
    }

    @Test
    @DisplayName("limpa os recebimentos anteriores ao corte")
    void deveApagarAntigosQuandoLimpa() {
        Instant antigo = AGORA.minusSeconds(3600);
        recebimentos().registrar("Obra", "o-1", false, antigo);
        recebimentos().registrar("Obra", "o-2", false, AGORA);

        assertThat(recebimentos().limparAntesDe(AGORA)).isEqualTo(1);
        assertThat(recebimentos().contarDepoisDe(null)).isEqualTo(1);
    }

    @Test
    @DisplayName("recusa limite não positivo")
    void deveRecusarQuandoLimiteInvalido() {
        assertThatThrownBy(() -> recebimentos().listarDepoisDe(null, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
