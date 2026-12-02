package br.ufg.inf.canteiro.comum.dto;

import java.time.Instant;

/**
 * Campos comuns a toda entidade sincronizável (ver modelo de domínio, seção 1).
 */
public interface RegistroSincronizavel {

    /**
     * Identificador global (UUID v4 em texto), gerado por quem cria o registro.
     *
     * @return identificador
     */
    String id();

    /**
     * Instante de criação (UTC). Imutável.
     *
     * @return instante de criação
     */
    Instant criadoEm();

    /**
     * Instante da última escrita (UTC), inclusive exclusão lógica. Base do "última escrita vence".
     *
     * @return instante da última escrita
     */
    Instant atualizadoEm();

    /**
     * Indica exclusão lógica.
     *
     * @return {@code true} se o registro foi excluído
     */
    boolean excluido();
}
