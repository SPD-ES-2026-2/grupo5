package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.Gravidade;
import br.ufg.inf.canteiro.comum.dominio.TipoOcorrencia;

import java.time.Instant;

/**
 * Fato registrado no diário de uma etapa (1:N).
 *
 * @param id           identificador UUID
 * @param criadoEm     instante de criação (UTC)
 * @param atualizadoEm instante da última escrita (UTC)
 * @param excluido     exclusão lógica
 * @param etapaId      etapa a que pertence
 * @param dataHora     quando aconteceu (não pode ser futura)
 * @param tipo         tipo da ocorrência
 * @param gravidade    gravidade ({@code ACIDENTE} exige média ou alta)
 * @param descricao    descrição (5–1000)
 * @param impactoDias  dias de atraso causados ({@code >= 0})
 */
public record OcorrenciaDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                            String etapaId, Instant dataHora, TipoOcorrencia tipo, Gravidade gravidade,
                            String descricao, int impactoDias)
        implements RegistroSincronizavel {
}
