package br.ufg.inf.canteiro.integrador;

/**
 * Lembra quais eventos já foram recebidos, para descartar entregas repetidas do mesmo evento.
 */
@FunctionalInterface
public interface RegistroIdempotencia {

    /**
     * Marca o evento como recebido.
     *
     * @param eventId identificador do evento
     * @return {@code true} se é a primeira vez que o evento chega; {@code false} se é repetido
     */
    boolean marcarSeNovo(String eventId);
}
