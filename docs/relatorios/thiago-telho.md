# Relatório de Contribuição

Aluno: Thiago Telho

## Etapa 1 (até dia 05/12/2026):

Como integrante 1 do projeto **Canteiro**, montei a base sobre a qual os outros três módulos foram construídos. A entrega está no commit [08922f5](https://github.com/SPD-ES-2026-2/grupo5/commit/08922f5), de 2 de dezembro de 2026, com 85 arquivos. Criei o projeto Maven com vários módulos, o POM pai com as versões das bibliotecas e o JaCoCo, e o `docker-compose.yml` que sobe o MongoDB e o Redis. [POM pai](../../pom.xml) · [Docker Compose](../../docker-compose.yml)

No módulo `comum`, escrevi as regras de domínio usadas pelo desktop e pela API: transições de status da obra, status da etapa derivado do percentual, sobreposição de períodos de alocação, situação do alvará, custo do consumo e validação de CPF. O módulo também recebeu os DTOs das oito entidades, as exceções de validação e o `CalculadoraResumoObra`. Coloquei o contrato de eventos no mesmo módulo, com `EventoSincronizacao`, o canal `crud-channel` e a serialização pelo `GsonFactory`. O formato mantém os campos do tutorial da disciplina e acrescenta `eventId` e `schemaVersion`. [Módulo comum](../../comum/README.md) · [Spec do comum](../specs/comum.md) · [Spec da sincronização](../specs/sincronizacao.md)

O integrador da Etapa 1 era o esqueleto previsto no plano: `RedisListenerServer` assina o canal com Lettuce e `RegistradorEventos` registra cada evento no log. Também redigi a documentação inicial do grupo, com as seções 1, 2, 4, 5 e 6, as decisões arquiteturais D1 a D14, as convenções de código e os diagramas de componentes e de sequência em PlantUML. [Introdução](../01-introducao.md) · [Plano](../02-plano.md) · [Modelagem](../04-modelagem.md) · [Decisões](../07-decisoes.md) · [Convenções](../specs/convencoes.md)

## Etapa 2 (até dia 10/12/2026):

Como integrante 1, defini o contrato dos aplicadores e concluí o integrador, no [PR #4](https://github.com/SPD-ES-2026-2/grupo5/pull/4). Coloquei a interface `Aplicador`, o `ProvedorAplicador` e a `FalhaAplicacaoException` em `comum`, e o integrador descobre as implementações de cada banco pelo `ServiceLoader`. Com isso o integrador compila e é testado sem SQLite nem MongoDB. [182c414](https://github.com/SPD-ES-2026-2/grupo5/commit/182c414) · [6064b06](https://github.com/SPD-ES-2026-2/grupo5/commit/6064b06) · [4541050](https://github.com/SPD-ES-2026-2/grupo5/commit/4541050)

Passei o processamento para uma única thread, que aplica os eventos na ordem de chegada. Cada `eventId` é marcado no Redis por 7 dias para descartar repetições. Uma falha recuperável vai para a fila de reprocessamento, um *sorted set* com esperas de 1 s, 5 s, 30 s, 2 min e 10 min. Quando as tentativas acabam, ou a falha é definitiva, o evento vai para a lista de mensagens mortas, que pode ser consultada e reenviada pelos comandos `mensagens-mortas` e `reprocessar-mortas`. [054a656](https://github.com/SPD-ES-2026-2/grupo5/commit/054a656) · [Integrador](../../integrador/README.md)

Atualizei a spec da sincronização, os diagramas e o README da raiz e registrei as decisões D15 a D21. No fechamento, ajustei o log do integrador para mostrar só os eventos, sem a DDL do ORMLite nem as mensagens de configuração do driver do MongoDB. O README do integrador registra 30 testes unitários e 4 de integração com Redis real, com 67,8% de cobertura de linhas, e o do `comum` registra 113 testes e 91,9%. [62558c4](https://github.com/SPD-ES-2026-2/grupo5/commit/62558c4) · [c9fa363](https://github.com/SPD-ES-2026-2/grupo5/commit/c9fa363)

**Status: Pronto.** O escopo da Etapa 2 entrou na `main` em 8 de dezembro de 2026. [Relatório no repositório](thiago-telho.md)
