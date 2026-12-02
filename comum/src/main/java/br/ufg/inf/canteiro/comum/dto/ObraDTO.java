package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.StatusObra;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Obra (canteiro) acompanhada pelo diário.
 *
 * @param id                 identificador UUID
 * @param criadoEm           instante de criação (UTC)
 * @param atualizadoEm       instante da última escrita (UTC)
 * @param excluido           exclusão lógica
 * @param nome               nome da obra (3–120)
 * @param endereco           endereço (até 200)
 * @param cidade             cidade (até 80)
 * @param uf                 sigla da UF, duas letras maiúsculas
 * @param responsavelTecnico engenheiro responsável (opcional, até 120)
 * @param dataInicio         data de início
 * @param dataPrevistaFim    data prevista de término ({@code >= dataInicio})
 * @param status             situação da obra
 */
public record ObraDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                      String nome, String endereco, String cidade, String uf, String responsavelTecnico,
                      LocalDate dataInicio, LocalDate dataPrevistaFim, StatusObra status)
        implements RegistroSincronizavel {
}
