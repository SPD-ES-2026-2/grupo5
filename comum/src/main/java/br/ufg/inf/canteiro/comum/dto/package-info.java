/**
 * DTOs imutáveis ({@code record}), um por entidade do domínio, mais o {@link br.ufg.inf.canteiro.comum.dto.ResumoObraDTO}.
 *
 * <p>São a linguagem comum entre os módulos: o ORM e o MongoDB mapeiam de/para eles e eles viajam,
 * serializados em JSON, dentro do evento de sincronização.</p>
 */
package br.ufg.inf.canteiro.comum.dto;
