package br.ufg.inf.canteiro.orm.persister;

import br.ufg.inf.canteiro.comum.dto.ObraDTO;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import br.ufg.inf.canteiro.orm.TesteComBanco;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersisterTest extends TesteComBanco {

    @Test
    @DisplayName("Instant vira texto ISO com 9 casas de fração, sem perda de precisão")
    void deveFormatarComLarguraFixaQuandoGravaInstant() {
        Instant comNanos = Instant.parse("2026-12-02T13:48:00.123456789Z");

        assertThat(InstantPersister.formatar(Instant.parse("2026-12-02T13:48:00Z")))
                .isEqualTo("2026-12-02T13:48:00.000000000Z");
        assertThat(InstantPersister.interpretar(InstantPersister.formatar(comNanos))).isEqualTo(comNanos);
        assertThat(InstantPersister.formatar(null)).isNull();
        assertThat(InstantPersister.interpretar(null)).isNull();
    }

    @Test
    @DisplayName("a ordem do texto gravado é a ordem cronológica")
    void deveOrdenarComoTextoQuandoInstantesTemFracoesDiferentes() {
        Instant redondo = Instant.parse("2026-12-02T13:48:00Z");
        Instant meioSegundo = Instant.parse("2026-12-02T13:48:00.5Z");

        assertThat(InstantPersister.formatar(redondo)).isLessThan(InstantPersister.formatar(meioSegundo));
        assertThat(redondo.toString()).isGreaterThan(meioSegundo.toString());
    }

    @Test
    @DisplayName("os persisters convertem nos dois sentidos e aceitam nulo")
    void deveConverterNosDoisSentidosQuandoUsaPersisters() throws Exception {
        LocalDatePersister datas = LocalDatePersister.getSingleton();
        InstantPersister instantes = InstantPersister.getSingleton();

        assertThat(datas.javaToSqlArg(null, LocalDate.of(2026, 1, 5))).isEqualTo("2026-01-05");
        assertThat(datas.sqlArgToJava(null, "2026-01-05", 0)).isEqualTo(LocalDate.of(2026, 1, 5));
        assertThat(datas.javaToSqlArg(null, null)).isNull();
        assertThat(datas.sqlArgToJava(null, null, 0)).isNull();
        assertThat(instantes.sqlArgToJava(null, "2026-12-02T13:48:00.000000000Z", 0))
                .isEqualTo(Instant.parse("2026-12-02T13:48:00Z"));
    }

    @Test
    @DisplayName("texto inválido gravado à mão vira PersistenciaException na leitura")
    void deveLancarPersistenciaExceptionQuandoTextoGravadoInvalido() throws Exception {
        ObraDTO obra = novaObra();
        executarCru("UPDATE obra SET data_inicio = '05/01/2026' WHERE id = '" + obra.id() + "'");

        assertThatThrownBy(() -> repos.obras().buscarPorId(obra.id())).isInstanceOf(PersistenciaException.class);

        executarCru("UPDATE obra SET data_inicio = '2026-01-05', criado_em = 'ontem' WHERE id = '" + obra.id() + "'");
        assertThatThrownBy(() -> repos.obras().listar()).isInstanceOf(PersistenciaException.class);
    }
}
