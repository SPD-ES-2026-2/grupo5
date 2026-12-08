package br.ufg.inf.canteiro.integrador;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Quanto esperar antes de cada nova tentativa de aplicar um evento que falhou (<i>backoff</i>).
 *
 * <p>A primeira tentativa acontece assim que o evento chega. Se falhar, ele é reprocessado depois de cada espera
 * da lista; esgotadas as esperas, vai para a fila de mensagens mortas.</p>
 */
public final class PoliticaReprocessamento {

    /** Esperas padrão: 1 s, 5 s, 30 s, 2 min e 10 min (5 reprocessamentos). */
    public static final List<Duration> ESPERAS_PADRAO = List.of(Duration.ofSeconds(1), Duration.ofSeconds(5),
            Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10));

    private final List<Duration> esperas;

    /**
     * Cria a política com as esperas informadas.
     *
     * @param esperas espera antes de cada reprocessamento, na ordem (ao menos uma)
     * @throws IllegalArgumentException se a lista for vazia ou tiver espera negativa
     */
    public PoliticaReprocessamento(List<Duration> esperas) {
        Objects.requireNonNull(esperas, "esperas");
        if (esperas.isEmpty() || esperas.stream().anyMatch(Duration::isNegative)) {
            throw new IllegalArgumentException("Informe ao menos uma espera, nenhuma negativa");
        }
        this.esperas = List.copyOf(esperas);
    }

    /**
     * Política padrão ({@link #ESPERAS_PADRAO}).
     *
     * @return política padrão
     */
    public static PoliticaReprocessamento padrao() {
        return new PoliticaReprocessamento(ESPERAS_PADRAO);
    }

    /**
     * Quantidade máxima de reprocessamentos de um evento.
     *
     * @return número de reprocessamentos permitidos
     */
    public int maximoReprocessamentos() {
        return esperas.size();
    }

    /**
     * Indica se ainda cabe um reprocessamento depois de {@code falhas} tentativas fracassadas.
     *
     * @param falhas tentativas que já falharam (a primeira conta)
     * @return {@code true} se o evento deve voltar para a fila de reprocessamento
     */
    public boolean permiteNovaTentativa(int falhas) {
        return falhas >= 1 && falhas <= esperas.size();
    }

    /**
     * Espera antes do próximo reprocessamento, depois de {@code falhas} tentativas fracassadas.
     *
     * @param falhas tentativas que já falharam (1 para a primeira falha)
     * @return espera até a próxima tentativa
     * @throws IllegalArgumentException se não couber nova tentativa
     */
    public Duration esperaAposFalhas(int falhas) {
        if (!permiteNovaTentativa(falhas)) {
            throw new IllegalArgumentException("Sem nova tentativa depois de " + falhas + " falha(s)");
        }
        return esperas.get(falhas - 1);
    }
}
