package br.ufg.inf.canteiro.api.servico;

import br.ufg.inf.canteiro.api.evento.PublicadorEventos;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Base dos serviços: relógio, publicador de eventos e utilidades de carimbo de tempo e identificador.
 */
abstract class ServicoBase {

    /** Publica o evento de sincronização após cada escrita. */
    protected final PublicadorEventos publicador;
    /** Relógio injetável (testes usam um relógio fixo). */
    protected final Clock relogio;

    ServicoBase(PublicadorEventos publicador, Clock relogio) {
        this.publicador = publicador;
        this.relogio = relogio;
    }

    /**
     * Instante atual truncado em milissegundos: é a precisão do tipo {@code Date} do MongoDB, então o valor
     * devolvido na resposta e publicado no evento é exatamente o que fica gravado.
     */
    protected Instant agora() {
        return relogio.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    /**
     * Data de hoje no fuso do relógio da aplicação.
     */
    protected LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    /**
     * Usa o id enviado pelo cliente ou gera um UUID novo.
     */
    protected static String idOuNovo(String id) {
        return id != null ? id : UUID.randomUUID().toString();
    }
}
