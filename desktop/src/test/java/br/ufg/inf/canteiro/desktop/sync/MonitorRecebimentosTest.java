package br.ufg.inf.canteiro.desktop.sync;

import br.ufg.inf.canteiro.orm.Banco;
import br.ufg.inf.canteiro.orm.repositorio.Repositorios;
import br.ufg.inf.canteiro.orm.sincronizacao.RepositorioRecebimentos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("MonitorRecebimentos")
class MonitorRecebimentosTest {

    private static final Instant ABERTURA = Instant.parse("2026-12-02T13:00:00Z");

    @TempDir
    Path pasta;

    private Banco banco;
    private RepositorioRecebimentos recebimentos;
    private MonitorRecebimentos monitor;

    @BeforeEach
    void preparar() {
        banco = new Banco("jdbc:sqlite:" + pasta.resolve("recebimentos.sqlite"), Clock.fixed(ABERTURA, ZoneOffset.UTC));
        recebimentos = new Repositorios(banco).recebimentos();
        monitor = new MonitorRecebimentos(recebimentos, ABERTURA);
    }

    @AfterEach
    void fechar() {
        banco.close();
    }

    @Test
    @DisplayName("ignora o que chegou antes da abertura do programa")
    void deveIgnorarRecebimentosAnterioresQuandoAbre() {
        recebimentos.registrar("Obra", "o1", false, ABERTURA.minusSeconds(60));
        recebimentos.registrar("Obra", "o2", false, ABERTURA);

        assertThat(monitor.contarNovos()).isZero();
    }

    @Test
    @DisplayName("conta os novos e, depois de vistos, só volta a contar o que chegar em seguida")
    void deveZerarQuandoMarcaVistosEContarOsSeguintes() {
        recebimentos.registrar("Obra", "o1", false, ABERTURA.plusSeconds(1));
        recebimentos.registrar("Etapa", "e1", true, ABERTURA.plusSeconds(2));

        assertThat(monitor.contarNovos()).isEqualTo(2);
        monitor.marcarVistos();
        assertThat(monitor.vistosAte()).isEqualTo(ABERTURA.plusSeconds(2));
        assertThat(monitor.contarNovos()).isZero();

        recebimentos.registrar("Material", "m1", false, ABERTURA.plusSeconds(3));
        assertThat(monitor.contarNovos()).isEqualTo(1);
    }

    @Test
    @DisplayName("marcar vistos sem ter contado não esconde recebimentos ainda não exibidos")
    void deveManterNaoContadosQuandoMarcaVistosAntesDeContar() {
        recebimentos.registrar("Obra", "o1", false, ABERTURA.plusSeconds(1));

        monitor.marcarVistos();

        assertThat(monitor.contarNovos()).isEqualTo(1);
    }
}
