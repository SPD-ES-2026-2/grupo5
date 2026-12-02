package br.ufg.inf.canteiro.comum.dto;

import br.ufg.inf.canteiro.comum.dominio.Funcao;

import java.time.Instant;

/**
 * Funcionário que pode ser alocado em obras.
 *
 * @param id           identificador UUID
 * @param criadoEm     instante de criação (UTC)
 * @param atualizadoEm instante da última escrita (UTC)
 * @param excluido     exclusão lógica
 * @param nome         nome (3–120)
 * @param cpf          CPF com 11 dígitos, sem máscara (único)
 * @param funcao       função cadastral
 * @param telefone     telefone com 10 ou 11 dígitos, sem máscara (opcional)
 * @param ativo        se pode receber novas alocações
 */
public record FuncionarioDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                             String nome, String cpf, Funcao funcao, String telefone, boolean ativo)
        implements RegistroSincronizavel {
}
