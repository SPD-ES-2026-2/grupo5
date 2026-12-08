package br.ufg.inf.canteiro.integrador;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MensagensJsonTest {

    @Test
    @DisplayName("item de reprocessamento e mensagem morta sobrevivem à ida e volta em JSON")
    void devePreservarCamposQuandoIdaEVoltaJson() {
        ItemReprocessamento item = new ItemReprocessamento("{\"a\":1}", 3, "falhou");
        MensagemMorta morta = new MensagemMorta("{\"a\":1}", 6, "esgotou", Eventos.AGORA);

        assertThat(ItemReprocessamento.deJson(item.paraJson())).isEqualTo(item);
        assertThat(MensagemMorta.deJson(morta.paraJson())).isEqualTo(morta);
    }

    @Test
    @DisplayName("recusa contagem de falhas negativa")
    void deveRecusarQuandoFalhasNegativas() {
        assertThatThrownBy(() -> new ItemReprocessamento("x", -1, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("lista as mensagens mortas de forma legível")
    void deveListarMortasQuandoComandoExecutado() {
        FilaEmMemoria fila = new FilaEmMemoria();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream saida = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        Main.listarMortas(fila, saida);
        fila.registrarMorta(new MensagemMorta("{\"evento\":1}", 6, "Mongo fora", Eventos.AGORA));
        Main.listarMortas(fila, saida);

        assertThat(bytes.toString(StandardCharsets.UTF_8)).contains("Nenhuma mensagem morta.")
                .contains("1 mensagem(ns) morta(s)").contains("6 falha(s) · Mongo fora").contains("{\"evento\":1}");
    }

    @Test
    @DisplayName("o resumo traz todos os contadores")
    void deveResumirTodosContadoresQuandoSolicitado() {
        EstatisticasIntegrador e = new EstatisticasIntegrador();
        e.recebido();
        e.aplicado();
        e.descartadoLww();
        e.duplicado();
        e.reagendado();
        e.morto();
        e.invalido();
        e.semAplicador();

        assertThat(e.resumo()).isEqualTo("recebidos=1, aplicados=1, descartados(LWW)=1, duplicados=1, "
                + "reagendados=1, mortos=1, inválidos=1, sem aplicador=1");
    }
}
