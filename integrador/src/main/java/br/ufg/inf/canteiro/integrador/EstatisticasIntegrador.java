package br.ufg.inf.canteiro.integrador;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Contadores do integrador desde o início do processo, mostrados periodicamente no log.
 */
public class EstatisticasIntegrador {

    private final AtomicLong recebidos = new AtomicLong();
    private final AtomicLong aplicados = new AtomicLong();
    private final AtomicLong descartadosLww = new AtomicLong();
    private final AtomicLong duplicados = new AtomicLong();
    private final AtomicLong reagendados = new AtomicLong();
    private final AtomicLong mortos = new AtomicLong();
    private final AtomicLong invalidos = new AtomicLong();
    private final AtomicLong semAplicador = new AtomicLong();

    /** Conta uma mensagem recebida do canal. */
    public void recebido() {
        recebidos.incrementAndGet();
    }

    /** Conta um evento gravado no banco de destino. */
    public void aplicado() {
        aplicados.incrementAndGet();
    }

    /** Conta um evento descartado porque o destino já tinha versão mais recente. */
    public void descartadoLww() {
        descartadosLww.incrementAndGet();
    }

    /** Conta um evento repetido (mesmo {@code eventId}). */
    public void duplicado() {
        duplicados.incrementAndGet();
    }

    /** Conta um evento que voltou para a fila de reprocessamento. */
    public void reagendado() {
        reagendados.incrementAndGet();
    }

    /** Conta um evento enviado para a fila de mensagens mortas. */
    public void morto() {
        mortos.incrementAndGet();
    }

    /** Conta uma mensagem que nem era um evento válido. */
    public void invalido() {
        invalidos.incrementAndGet();
    }

    /** Conta um evento cujo banco de destino não tem aplicador instalado. */
    public void semAplicador() {
        semAplicador.incrementAndGet();
    }

    /**
     * Mensagens recebidas do canal.
     *
     * @return total
     */
    public long getRecebidos() {
        return recebidos.get();
    }

    /**
     * Eventos aplicados no destino.
     *
     * @return total
     */
    public long getAplicados() {
        return aplicados.get();
    }

    /**
     * Eventos descartados pela regra "última escrita vence".
     *
     * @return total
     */
    public long getDescartadosLww() {
        return descartadosLww.get();
    }

    /**
     * Eventos repetidos descartados.
     *
     * @return total
     */
    public long getDuplicados() {
        return duplicados.get();
    }

    /**
     * Vezes em que um evento voltou para a fila de reprocessamento.
     *
     * @return total
     */
    public long getReagendados() {
        return reagendados.get();
    }

    /**
     * Eventos enviados para a fila de mensagens mortas.
     *
     * @return total
     */
    public long getMortos() {
        return mortos.get();
    }

    /**
     * Mensagens inválidas recebidas.
     *
     * @return total
     */
    public long getInvalidos() {
        return invalidos.get();
    }

    /**
     * Eventos ignorados por falta de aplicador para o banco de destino.
     *
     * @return total
     */
    public long getSemAplicador() {
        return semAplicador.get();
    }

    /**
     * Resumo em uma linha, para o log.
     *
     * @return texto com todos os contadores
     */
    public String resumo() {
        return "recebidos=" + recebidos + ", aplicados=" + aplicados + ", descartados(LWW)=" + descartadosLww
                + ", duplicados=" + duplicados + ", reagendados=" + reagendados + ", mortos=" + mortos
                + ", inválidos=" + invalidos + ", sem aplicador=" + semAplicador;
    }
}
