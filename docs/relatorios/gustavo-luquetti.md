# Relatório de Contribuição

Aluno: Gustavo Luquetti

## Etapa 1 (até dia 05/12/2026):

Como integrante 4 do projeto **Canteiro**, implementei a API REST do escritório, em Spring Boot com MongoDB. A entrega entrou na `main` em 2 de dezembro de 2026 pelo [PR #2](https://github.com/SPD-ES-2026-2/grupo5/pull/2). Escrevi primeiro a spec da API e do modelo documental. O alvará é um subdocumento embutido na obra, e as demais relações usam coleções separadas com o id do pai. Os índices únicos são parciais, para valer só entre registros não excluídos. [574d8f1](https://github.com/SPD-ES-2026-2/grupo5/commit/574d8f1) · [4b73b6c](https://github.com/SPD-ES-2026-2/grupo5/commit/4b73b6c) · [c88b3e5](https://github.com/SPD-ES-2026-2/grupo5/commit/c88b3e5) · [Spec da API](../specs/api-rest.md)

Os serviços aplicam as regras do `comum` e fazem a exclusão lógica em cascata. Os controladores REST devolvem os status HTTP de cada caso, o cabeçalho `Location` na criação e erros no formato `ProblemDetail` da RFC 9457. Montei a coleção `canteiro.http` com exemplos de todas as rotas. [cb178f9](https://github.com/SPD-ES-2026-2/grupo5/commit/cb178f9) · [7eb118b](https://github.com/SPD-ES-2026-2/grupo5/commit/7eb118b) · [Coleção de requisições](../api/canteiro.http)

Cada escrita da API publica um evento no Redis. Quando a publicação falha, o evento é guardado na coleção `outbox` do MongoDB e uma tarefa agendada tenta de novo a cada 15 segundos. Assim o escritório tem, desde a Etapa 1, a mesma garantia de entrega do desktop. [5e43ad1](https://github.com/SPD-ES-2026-2/grupo5/commit/5e43ad1) · [3ecf0d6](https://github.com/SPD-ES-2026-2/grupo5/commit/3ecf0d6) · [README da API](../../api/README.md)

## Etapa 2 (até dia 10/12/2026):

Como integrante 4, criei o módulo `persistencia-odm` no [PR #5](https://github.com/SPD-ES-2026-2/grupo5/pull/5). O integrador é um processo Java sem Spring, por isso fiz o mapeamento objeto-documento sobre o driver oficial do MongoDB. O `ConversorDocumentos` grava os DTOs no mesmo formato que o Spring Data usa na API, e a API lê sem adaptação o que o integrador gravou. O `AplicadorMongo` aplica a regra da última escrita em uma operação atômica e atualiza campo a campo, para preservar o alvará embutido. [011b8d3](https://github.com/SPD-ES-2026-2/grupo5/commit/011b8d3) · [Spec do ODM](../specs/persistencia-odm.md) · [README do módulo](../../persistencia-odm/README.md)

Na API, passei a tratar a publicação sem assinantes no canal como não entregue. O `PUBLISH` que responde zero lança `SemAssinantesException`, e o evento fica no outbox até o integrador voltar. Documentei a mudança na spec e no README e incluí o módulo novo na tabela do README da raiz. [63e405c](https://github.com/SPD-ES-2026-2/grupo5/commit/63e405c) · [55b1375](https://github.com/SPD-ES-2026-2/grupo5/commit/55b1375) · [993eb0c](https://github.com/SPD-ES-2026-2/grupo5/commit/993eb0c) · [affa856](https://github.com/SPD-ES-2026-2/grupo5/commit/affa856)

O README da API registra 115 testes sem Docker e 6 de integração com contêineres, com 93,9% de cobertura de linhas. O do `persistencia-odm` registra 18 testes, dos quais 9 exercitam o `AplicadorMongo` em um MongoDB real, e 62,7% de linhas sem Docker. [Testes da API](../../api/README.md#testes) · [Testes do ODM](../../persistencia-odm/README.md#resultados-dos-testes)

**Status: Pronto.** O escopo da Etapa 2 entrou na `main` em 8 de dezembro de 2026. [Relatório no repositório](gustavo-luquetti.md)
