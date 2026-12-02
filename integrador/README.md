# Módulo `integrador` — sincronização via Redis Pub/Sub

Processo separado que assina o canal **`crud-channel`** do Redis com o cliente **Lettuce**, no mesmo formato do
`RedisListenerServer` do tutorial da disciplina. Especificação: [`docs/specs/sincronizacao.md`](../docs/specs/sincronizacao.md).

## Etapa 1 (este código)

| Classe | Papel |
|---|---|
| `Main` | Lê `canteiro.redis.url` (padrão `redis://localhost:6379`), assina o canal e fica no ar até Ctrl+C |
| `RedisListenerServer` | `connectPubSub()` + `RedisPubSubAdapter` + `subscribe("crud-channel")`; entrega cada mensagem ao processador |
| `ProcessadorEventos` | Interface do tratamento de cada mensagem (ponto de extensão da etapa 2) |
| `RegistradorEventos` | Desserializa o `EventoSincronizacao`, confere o DTO e registra no log origem → destino, operação, entidade e id; descarta mensagens inválidas com aviso |

Exemplo de saída:

```
13:48:02.114 INFO  RegistradorEventos - [BD1 → BD2] CREATE Ocorrencia id=6f1c… atualizadoEm=2026-12-02T13:48:00Z excluido=false (eventId=…, canal=crud-channel)
```

## Etapa 2 (planejado)

Idempotência (`SET canteiro:sync:evt:{eventId} NX EX`), "última escrita vence", transformadores relacional ↔
documental (alvará em tabela própria × subdocumento), `AplicadorSqlite` (via `persistencia-orm`, sem gerar outbox) e
`AplicadorMongo`, fila de reprocessamento com *backoff* e DLQ.

## Executar e testar

```bash
docker compose up -d redis
mvn -pl integrador exec:java                                   # assina o canal e mostra os eventos
mvn -pl integrador exec:java -Dcanteiro.redis.url=redis://outro-host:6379

mvn -pl integrador verify            # testes unitários (sem Docker)
mvn -Pintegracao -pl integrador verify   # inclui o teste com Redis real (Testcontainers)
```

Para publicar um evento de teste à mão: `docker exec -it canteiro-redis redis-cli PUBLISH crud-channel '<json>'`.

## Resultados dos testes

| Classe de teste | Casos | O que verifica | Docker? |
|---|---|---|---|
| `RegistradorEventosTest` | 2 | evento válido é registrado; mensagem inválida é descartada sem exceção | não |
| `RedisListenerServerIntegracaoTest` | 1 | evento publicado no `crud-channel` chega ao processador | sim (`@Tag("integracao")`) |

Cobertura de linhas sem Docker: 32,7% (o `RedisListenerServer` e o `Main` só são exercitados pelo teste de integração).
