/**
 * Entidades anotadas com ORMLite: uma classe por tabela SQLite.
 *
 * <p>{@link br.ufg.inf.canteiro.orm.modelo.EntidadeBase} traz os atributos de sincronização (id UUID, carimbos de
 * tempo, exclusão lógica). As relações do modelo de domínio aparecem assim: 1:1 Obra–Alvará (chave estrangeira em
 * {@code alvara.obra_id} + índice único parcial), 1:N Obra–Etapa e Etapa–Ocorrência (chave estrangeira no lado
 * "N" + {@code ForeignCollection} no lado "1") e N:M Funcionário–Obra e Material–Etapa (classes associativas
 * {@link br.ufg.inf.canteiro.orm.modelo.Alocacao} e {@link br.ufg.inf.canteiro.orm.modelo.Consumo}).
 * {@link br.ufg.inf.canteiro.orm.modelo.RegistroOutbox} é a tabela do outbox.</p>
 *
 * <p>Chaves estrangeiras são gravadas como {@code VARCHAR REFERENCES tabela(id)}, verificadas pelo SQLite porque o
 * {@link br.ufg.inf.canteiro.orm.Banco} liga {@code PRAGMA foreign_keys}. A entidade referenciada vem só com o id
 * (sem auto-refresh).</p>
 */
package br.ufg.inf.canteiro.orm.modelo;
