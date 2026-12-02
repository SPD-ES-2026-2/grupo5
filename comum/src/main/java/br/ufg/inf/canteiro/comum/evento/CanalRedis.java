package br.ufg.inf.canteiro.comum.evento;

/**
 * Nomes de canais e chaves do Redis usados na sincronização.
 */
public final class CanalRedis {

    /** Canal Pub/Sub onde todos os eventos de CRUD são publicados (mesmo nome do tutorial). */
    public static final String CRUD = "crud-channel";

    /** Prefixo da chave de idempotência: {@code canteiro:sync:evt:{eventId}}. */
    public static final String PREFIXO_EVENTO_PROCESSADO = "canteiro:sync:evt:";

    /** Validade da chave de idempotência, em segundos (7 dias). */
    public static final long TTL_EVENTO_PROCESSADO_SEGUNDOS = 7L * 24 * 60 * 60;

    /** Lista de reprocessamento de eventos que falharam ao ser aplicados. */
    public static final String FILA_REPROCESSAMENTO = "canteiro:sync:retry";

    /** Lista de mensagens mortas (eventos que esgotaram as tentativas). */
    public static final String FILA_MENSAGENS_MORTAS = "canteiro:sync:dlq";

    /** Endereço padrão do Redis, sobrescrevível pela propriedade {@code canteiro.redis.url}. */
    public static final String URL_PADRAO = "redis://localhost:6379";

    private CanalRedis() {
    }

    /**
     * Monta a chave de idempotência de um evento.
     *
     * @param eventId identificador do evento
     * @return chave {@code canteiro:sync:evt:{eventId}}
     */
    public static String chaveEventoProcessado(String eventId) {
        return PREFIXO_EVENTO_PROCESSADO + eventId;
    }
}
