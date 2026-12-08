# Módulo `integrador` — sincronização via Redis Pub/Sub

Processo separado que assina o canal **`crud-channel`** do Redis com o cliente **Lettuce** (no mesmo formato do
`RedisListenerServer` do tutorial da disciplina) e aplica cada evento **no banco oposto à origem**: o que veio do
canteiro (BD1, SQLite) vai para o MongoDB do escritório (BD2), e vice-versa.
Especificação: [`docs/specs/sincronizacao.md`](../docs/specs/sincronizacao.md).

## Como funciona

```
Redis crud-channel ─► RedisListenerServer ─► Integrador (fila de 1 thread) ─► ProcessadorSincronizacao
                                                    ▲                              │ idempotência (SET NX EX)
                                        a cada 1 s: │                              │ Aplicador do banco oposto
                                   reprocessa os    │                              ▼
                                   vencidos ── FilaReprocessamentoRedis ◄── falha recuperável (ZADD)
                                                    └──► mensagens mortas (LPUSH) ◄── falha definitiva / esgotou
```

| Classe | Papel |
|---|---|
| `Main` | Lê a configuração, carrega os aplicadores, assina o canal e fica no ar até Ctrl+C; também atende os comandos `mensagens-mortas` e `reprocessar-mortas` |
| `RedisListenerServer` | `connectPubSub()` + `RedisPubSubAdapter` + `subscribe("crud-channel")`; entrega cada mensagem ao receptor |
| `Integrador` | Executor de **uma thread**: o receptor só enfileira (não bloqueia o Lettuce) e os eventos são aplicados em ordem; agenda o reprocessamento a cada 1 s e um resumo dos contadores a cada minuto |
| `ProcessadorSincronizacao` | Desserializa o evento, verifica a idempotência, chama o `Aplicador` do banco oposto e trata o resultado: aplicado, descartado por "última escrita vence", falha recuperável (nova tentativa) ou definitiva (mensagens mortas) |
| `CarregadorAplicadores` | Descobre os aplicadores com `ServiceLoader` (`ProvedorAplicador` de `comum`); recusa dois provedores para o mesmo banco |
| `RegistroIdempotenciaRedis` | `SET canteiro:sync:evt:{eventId} 1 NX EX 604800` (7 dias) |
| `FilaReprocessamentoRedis` | *Sorted set* `canteiro:sync:retry` (score = próxima tentativa) e lista `canteiro:sync:dlq` (mensagens mortas) |
| `PoliticaReprocessamento` | Esperas 1 s, 5 s, 30 s, 2 min, 10 min (5 reprocessamentos) |
| `EstatisticasIntegrador` | Contadores: recebidos, aplicados, descartados por LWW, duplicados, reagendados, mortos, inválidos |

Os aplicadores **não** estão neste módulo: `AplicadorSqlite` vem de `persistencia-orm` e `AplicadorMongo` de
`persistencia-odm`, ambos como dependências `runtime` (o integrador só conhece a interface `Aplicador` de `comum`).

Exemplo de saída:

```
16:33:40.448 INFO  ProcessadorSincronizacao - [BD1 → BD2] CREATE Obra id=911a6e75-… — aplicado
16:33:40.554 INFO  ProcessadorSincronizacao - [BD2 → BD1] UPDATE Obra id=911a6e75-… — aplicado
16:33:40.675 INFO  ProcessadorSincronizacao - [BD1 → BD2] UPDATE Obra id=911a6e75-… — descartado: o destino já tem versão mais recente (última escrita vence)
16:33:41.184 WARN  ProcessadorSincronizacao - [BD2 → BD1] CREATE Etapa id=6f0d9c1e-… — falhou (…); nova tentativa em 1 s (falha 1 de 6)
```

## Configuração

| Propriedade (`-D…`) | Padrão | Uso |
|---|---|---|
| `canteiro.redis.url` | `redis://localhost:6379` | Pub/Sub, idempotência e filas |
| `canteiro.db.url` | `jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite` | SQLite do canteiro — o **mesmo arquivo** do desktop |
| `canteiro.mongo.uri` (ou variável `CANTEIRO_MONGO_URI`) | `mongodb://localhost:27017/canteiro` | MongoDB do escritório — o mesmo banco da API |

## Executar e testar

```bash
docker compose up -d
mvn -pl integrador exec:java                                       # assina o canal e aplica os eventos
mvn -pl integrador exec:java -Dcanteiro.db.url=jdbc:sqlite:/caminho/canteiro.sqlite
mvn -pl integrador exec:java -Dexec.args=mensagens-mortas          # lista as mensagens mortas
mvn -pl integrador exec:java -Dexec.args=reprocessar-mortas        # devolve as mortas para a fila

mvn -pl integrador verify                # testes unitários (sem Docker)
mvn -Pintegracao -pl integrador verify   # inclui os testes com Redis real (Testcontainers)
```

O caminho completo (desktop → Redis → integrador → MongoDB e volta) é testado no módulo
[`testes-e2e`](../testes-e2e/README.md).

## Resultados dos testes

| Classe de teste | Casos | O que verifica | Docker? |
|---|---|---|---|
| `ProcessadorSincronizacaoTest` | 14 | aplicado nos dois sentidos, duplicado, LWW, mensagem inválida, sem aplicador, falha recuperável/inesperada/definitiva, esperas e desistência, falha da idempotência ou da fila | não |
| `IntegradorTest` | 5 | receptor só enfileira; reprocessa só os vencidos; tarefas periódicas; erro na fila não derruba a rodada; fechado não aceita trabalho | não |
| `CarregadorAplicadoresTest` | 4 | um aplicador por banco; provedor duplicado é erro; provedores reais do classpath; fechar ignora erros | não |
| `MensagensJsonTest` | 4 | item de reprocessamento e mensagem morta em JSON; listagem legível; resumo dos contadores | não |
| `PoliticaReprocessamentoTest` | 3 | esperas padrão, fim das tentativas, validação | não |
| `FilaReprocessamentoRedisIntegracaoTest` | 3 | *sorted set* (só vencidos, cada um uma vez), mensagens mortas, idempotência com expiração | sim (`@Tag("integracao")`) |
| `RedisListenerServerIntegracaoTest` | 1 | evento publicado no `crud-channel` chega ao processador | sim (`@Tag("integracao")`) |

Cobertura (JaCoCo, `mvn -pl integrador verify`, sem Docker): **67,8 % das linhas** e 71,0 % dos ramos. As classes
que falam com o Redis (`RedisListenerServer`, `FilaReprocessamentoRedis`, `RegistroIdempotenciaRedis`) e o `Main`
só são exercitados pelos testes de integração e pelo módulo `testes-e2e`.
