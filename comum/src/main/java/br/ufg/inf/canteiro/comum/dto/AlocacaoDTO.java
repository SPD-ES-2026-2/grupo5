package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.Funcao;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Alocação de um funcionário numa obra: entidade associativa da relação N:M Funcionário–Obra.
 *
 * @param id            identificador UUID
 * @param criadoEm      instante de criação (UTC)
 * @param atualizadoEm  instante da última escrita (UTC)
 * @param excluido      exclusão lógica
 * @param funcionarioId funcionário alocado (deve estar ativo)
 * @param obraId        obra (não pode estar concluída)
 * @param funcaoNaObra  função exercida nesta obra
 * @param dataInicio    início da alocação
 * @param dataFim       fim da alocação; {@code null} = em aberto
 */
public record AlocacaoDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                          String funcionarioId, String obraId, Funcao funcaoNaObra,
                          LocalDate dataInicio, LocalDate dataFim)
        implements RegistroSincronizavel {
}
