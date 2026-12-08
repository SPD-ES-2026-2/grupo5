package br.ufg.inf.canteiro.comum.sincronizacao;

import br.ufg.inf.canteiro.comum.evento.EventoSincronizacao;
import br.ufg.inf.canteiro.comum.evento.Origem;

/**
 * Grava num banco de destino os registros que chegam em eventos do outro banco.
 *
 * <p>Regras que toda implementação deve seguir (ver {@code docs/specs/sincronizacao.md}):</p>
 * <ul>
 *   <li><b>última escrita vence</b>: aplica se o registro não existir no destino ou se o {@code atualizadoEm}
 *       do evento for mais recente; no empate vence o escritório ({@code BD2});</li>
 *   <li><b>sem eco</b>: a gravação não pode gerar um novo evento de sincronização;</li>
 *   <li>exclusões chegam como o DTO com {@code excluido = true} e são gravadas como exclusão lógica.</li>
 * </ul>
 */
public interface Aplicador extends AutoCloseable {

    /**
     * Banco em que este aplicador grava. Recebe os eventos cuja origem é o banco oposto.
     *
     * @return {@code BD1} (SQLite do canteiro) ou {@code BD2} (MongoDB do escritório)
     */
    Origem banco();

    /**
     * Aplica o registro contido no evento.
     *
     * @param evento evento recebido, com origem no banco oposto a {@link #banco()}
     * @return {@link ResultadoAplicacao#APLICADO} ou {@link ResultadoAplicacao#DESCARTADO_LWW}
     * @throws FalhaAplicacaoException se não foi possível aplicar; o integrador tenta de novo quando a falha é
     *                                 recuperável
     */
    ResultadoAplicacao aplicar(EventoSincronizacao evento);

    /**
     * Libera conexões com o banco. A implementação padrão não faz nada.
     */
    @Override
    default void close() {
        // sem recursos por padrão
    }
}
