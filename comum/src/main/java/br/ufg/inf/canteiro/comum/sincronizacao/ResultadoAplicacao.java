package br.ufg.inf.canteiro.comum.sincronizacao;

/**
 * Desfecho de um evento entregue a um {@link Aplicador}.
 */
public enum ResultadoAplicacao {

    /** O registro foi gravado no banco de destino (inserido ou substituído). */
    APLICADO,

    /** O destino já tinha uma versão mais recente do registro; o evento foi descartado ("última escrita vence"). */
    DESCARTADO_LWW
}
