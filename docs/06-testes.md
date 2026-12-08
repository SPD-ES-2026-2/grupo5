# Seção 6 — Testes unitários

## 6.1 Estratégia

| Nível | Ferramentas | Onde | Precisa de Docker? |
|---|---|---|---|
| Regras de domínio (puras) | JUnit Jupiter, AssertJ | `comum` | não |
| Repositórios ORM | JUnit Jupiter + SQLite em arquivo temporário (`@TempDir`) | `persistencia-orm` | não |
| Serviços do desktop | JUnit Jupiter + SQLite temporário | `desktop` | não |
| Serviços da API | JUnit Jupiter + Mockito | `api` | não |
| Controllers REST | teste de fatia MVC do Spring | `api` | não |
| Processador do integrador | JUnit Jupiter + aplicadores, fila e relógio falsos | `integrador` | não |
| Repositórios e aplicador Mongo, fila no Redis | Testcontainers (`@Tag("integracao")`) | `api`, `persistencia-odm`, `integrador` | sim |
| Ponta a ponta (desktop → Redis → integrador → MongoDB e volta) | Testcontainers (`@Tag("integracao")`) | `testes-e2e` | sim |

Princípios: testes determinísticos (data/hora injetadas via `Clock`), um banco novo por teste, nenhum teste
depende da ordem de execução, nomes descritivos em português (`@DisplayName`).

## 6.2 Casos por módulo

> Visão geral. O detalhamento e os resultados de cada módulo ficam no `README.md` do próprio módulo
> (ex.: [`persistencia-orm/README.md`](../persistencia-orm/README.md)).

### `comum`
| Classe de teste | O que verifica |
|---|---|
| `ValidadorCpfTest` | CPFs válidos/inválidos, máscara, dígitos repetidos |
| `RegrasObraTest` | transições de status permitidas e proibidas; conclusão com etapa pendente |
| `RegrasEtapaTest` | status derivado do percentual; datas fora do intervalo da obra |
| `RegrasAlocacaoTest` | sobreposição de períodos (aberto, fechado, adjacente, outra obra) |
| `RegrasAlvaraTest` | vigente, a vencer (30 dias), vencido |
| `RegrasConsumoTest` | custo total com arredondamento HALF_EVEN |
| `CalculadoraResumoObraTest` | resumo com/sem etapas, ignora excluídos |
| `GsonFactoryTest` | ida e volta de DTOs e do `EventoSincronizacao` |

### `persistencia-orm`
| Classe de teste | O que verifica |
|---|---|
| `*RepositorioTest` (8) | CRUD + exclusão lógica de cada entidade |
| `AlvaraRepositorioTest` | unicidade 1:1 |
| `EtapaRepositorioTest` | coleção estrangeira 1:N e ordenação |
| `AlocacaoRepositorioTest` / `ConsumoRepositorioTest` | N:M navegável pelos dois lados; snapshot de custo |
| `ExclusaoCascataTest` | cascata lógica a partir da obra e da etapa |
| `OutboxTest` | um registro por escrita; rollback não deixa órfão |
| `AplicarRemotoTest` | última escrita vence; não gera outbox; registra o recebimento só quando aplica |
| `AplicadorSqliteTest` | evento do escritório aplicado/descartado (LWW, empate vence BD2); falha recuperável × definitiva |
| `RepositorioRecebimentosTest`, `ProvedorAplicadorSqliteTest` | aviso de recebimentos; criação pelo `ServiceLoader` |

### `desktop`
| Classe de teste | O que verifica |
|---|---|
| `ObraServiceTest`, `EtapaServiceTest`, `AlocacaoServiceTest`, `ConsumoServiceTest` | casos de uso sobre SQLite real |
| `PublicadorOutboxTest` | publica pendentes; falha mantém pendente e incrementa tentativas; `PUBLISH` sem assinantes = integrador offline |
| `MonitorRecebimentosTest` | aviso "alterações recebidas do escritório": conta só as novas e zera ao marcar como vistas |

### `api`
| Classe de teste | O que verifica |
|---|---|
| `ObraServicoTest`, `EtapaServicoTest`, `AlocacaoServicoTest`, `ConsumoServicoTest` | regras, cascata, publicação de evento |
| `ObraControllerTest` e demais | status HTTP, `Location`, `ProblemDetail` |
| `*MapperTest` | documento ↔ DTO, alvará embutido |
| `PublicadorEventosTest` | falha do Redis grava no outbox |
| `CanalRedisLettuceIntegracaoTest` | `PUBLISH` sem assinantes lança `SemAssinantesException` (evento fica no outbox) |

### `persistencia-odm`
| Classe de teste | O que verifica |
|---|---|
| `ConversorDocumentosTest` | DTO ↔ documento no formato do Spring Data (datas, `Decimal128`, enums, alvará embutido) |
| `AplicadorMongoIntegracaoTest` | upsert, LWW atômico, `$unset` de nulos sem apagar o alvará, alvará sem obra = falha recuperável |

### `integrador`
| Classe de teste | O que verifica |
|---|---|
| `ProcessadorSincronizacaoTest` | aplicado, descartado por LWW, duplicado, falha recuperável → fila → sucesso, falha definitiva e tentativas esgotadas → mensagens mortas |
| `PoliticaReprocessamentoTest`, `IntegradorTest` | esperas 1 s…10 min; reprocessamento dos vencidos na thread única |
| `CarregadorAplicadoresTest` | descoberta dos aplicadores pelo `ServiceLoader`; provedor duplicado é erro |
| `FilaReprocessamentoRedisIntegracaoTest` | fila (*sorted set*) e mensagens mortas no Redis real |

### `testes-e2e`
| Classe de teste | O que verifica |
|---|---|
| `SincronizacaoPontaAPontaIntegracaoTest` | BD1 → BD2 e BD2 → BD1 completos, integrador fora do ar, conflito, duplicata, evento fora de ordem |

## 6.3 Resultados

`mvn clean verify` na raiz executa os testes unitários de todos os módulos (sem Docker) e gera o relatório do
JaCoCo de cada um em `<modulo>/target/site/jacoco/index.html`; `mvn -Pintegracao verify` inclui os testes com
Testcontainers. Os resultados — testes por classe, falhas e cobertura — ficam no `README.md` de cada módulo:

| Módulo | Resultados |
|---|---|
| `comum` | [comum/README.md — Resultados dos testes](../comum/README.md#resultados-dos-testes) |
| `persistencia-orm` | [persistencia-orm/README.md — Resultados dos testes](../persistencia-orm/README.md#resultados-dos-testes) |
| `desktop` | [desktop/README.md — Resultados](../desktop/README.md#resultados) |
| `api` | [api/README.md — Testes](../api/README.md#testes) |
| `integrador` | [integrador/README.md — Resultados dos testes](../integrador/README.md#resultados-dos-testes) |
| `persistencia-odm` | [persistencia-odm/README.md — Resultados dos testes](../persistencia-odm/README.md#resultados-dos-testes) |
| `testes-e2e` | [testes-e2e/README.md — Cenários](../testes-e2e/README.md#cenários) |
