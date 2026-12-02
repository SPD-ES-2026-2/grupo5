/**
 * Conversão entre entidades ORMLite e DTOs de {@code comum} (um mapper por entidade).
 *
 * <p>Na ida (entidade → DTO) as chaves estrangeiras viram ids ({@code obraId}, {@code etapaId}...). Na volta
 * (DTO → entidade) a entidade estrangeira é criada só com o id ({@code Obra.referencia(id)}), sem consulta ao
 * banco. Os mappers são funções puras, sem estado; os repositórios os usam internamente e o integrador pode
 * usá-los para transformar eventos.</p>
 */
package br.ufg.inf.canteiro.orm.mapper;
