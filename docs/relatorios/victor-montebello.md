# Relatório de Contribuição

Aluno: Victor Montebello

## Etapa 1 (até dia 05/12/2026):

Como integrante 2 do projeto **Canteiro**, implementei o módulo `persistencia-orm`, que grava o banco local do canteiro em SQLite com ORMLite. A entrega entrou na `main` em 2 de dezembro de 2026 pelo [PR #1](https://github.com/SPD-ES-2026-2/grupo5/pull/1). O histórico do Git registra minha autoria como Montebello, com o usuário `victormontebello`. Antes do código, escrevi a spec do modelo de domínio e do mapeamento ORM e o diagrama de classes em PlantUML. [b2f3bd1](https://github.com/SPD-ES-2026-2/grupo5/commit/b2f3bd1) · [68740ab](https://github.com/SPD-ES-2026-2/grupo5/commit/68740ab) · [Modelo de domínio](../specs/modelo-de-dominio.md)

A classe `Banco` abre o SQLite, cria as tabelas e os índices únicos parciais, que valem só entre registros não excluídos. As oito entidades usam as três cardinalidades do domínio: o alvará tem chave estrangeira única para a obra (1:1), etapas e ocorrências usam coleções estrangeiras (1:N), e alocação e consumo são tabelas associativas com atributos próprios (N:M). Também escrevi os persisters de data e os mappers entre entidade e DTO. [060d77e](https://github.com/SPD-ES-2026-2/grupo5/commit/060d77e) · [f938c5b](https://github.com/SPD-ES-2026-2/grupo5/commit/f938c5b) · [Spec do ORM](../specs/persistencia-orm.md)

O outbox transacional grava o evento na mesma transação da escrita, e um rollback não deixa evento órfão. Os repositórios aplicam as regras do `comum`, fazem a exclusão lógica em cascata a partir da obra e da etapa e oferecem o `aplicarRemoto`, que grava sem gerar evento de volta. Fechei a etapa com o README do módulo e o documento do diagrama de classes. [6ca84f6](https://github.com/SPD-ES-2026-2/grupo5/commit/6ca84f6) · [cd82844](https://github.com/SPD-ES-2026-2/grupo5/commit/cd82844) · [README do módulo](../../persistencia-orm/README.md) · [Diagrama de classes](../04a-diagrama-de-classes.md)

## Etapa 2 (até dia 10/12/2026):

Como integrante 2, entreguei o aplicador do SQLite no [PR #6](https://github.com/SPD-ES-2026-2/grupo5/pull/6). O `AplicadorSqlite` recebe os eventos do escritório e grava no banco do canteiro pela regra da última escrita, em que o empate favorece o escritório. Ele separa a falha recuperável, como a etapa que chega antes da obra, da falha definitiva, como o evento sem `id`. O `ProvedorAplicadorSqlite` registra a implementação para o `ServiceLoader` do integrador. [d4849a3](https://github.com/SPD-ES-2026-2/grupo5/commit/d4849a3) · [51328c9](https://github.com/SPD-ES-2026-2/grupo5/commit/51328c9)

Cada registro aplicado grava, na mesma transação, uma linha na tabela `recebimento_remoto`. O desktop lê essa tabela para avisar o mestre de obras das alterações que chegaram do escritório. Atualizei a spec e o README com o aplicador e os recebimentos. O README do módulo registra 131 testes sem falhas, com 93,6% de cobertura de linhas e 79,0% de ramos. Os testes usam um arquivo SQLite novo por caso e relógio fixo, sem Docker. [e137471](https://github.com/SPD-ES-2026-2/grupo5/commit/e137471) · [Resultados dos testes](../../persistencia-orm/README.md#resultados-dos-testes)

**Status: Pronto.** O escopo da Etapa 2 entrou na `main` em 8 de dezembro de 2026. [Relatório no repositório](victor-montebello.md)
