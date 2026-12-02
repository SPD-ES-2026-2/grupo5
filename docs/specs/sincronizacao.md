# Spec — Sincronização (contrato de eventos, outbox e integrador)

Base: tutorial "Integrador Redis" do professor (github.com/marceloakira/tutorials, pasta `integrador-redis`).
Mantemos o canal e os campos do `CrudOperation` dele e **estendemos** com o necessário para idempotência
e resolução de conflitos.

## 1. Papéis

| Origem | Código no evento | Banco | Quem publica |
|---|---|---|---|
| Desktop (canteiro) | `BD1` | SQLite (ORM) | `PublicadorOutbox` (desktop) |
| API (escritório) | `BD2` | MongoDB (ODM) | `PublicadorEventos` (api) |

O **integrador** é um processo separado que assina o canal e aplica cada evento **no banco oposto** à origem.

## 2. Formato do evento — `EventoSincronizacao` (em `comum/evento`)

```json
{
  "eventId": "6f1c2e9a-....",
  "entity": "Etapa",
  "operation": "UPDATE",
  "source": "BD1",
  "data": "{\"id\":\"...\",\"obraId\":\"...\",\"nome\":\"Fundação\",...}",
  "timestamp": "2026-12-02T13:48:00Z",
  "schemaVersion": 1
}
```

| Campo | Do tutorial? | Regra |
|---|---|---|
| `entity` | sim | um de `NomesEntidade`: `Obra`, `Alvara`, `Etapa`, `Ocorrencia`, `Funcionario`, `Alocacao`, `Material`, `Consumo` |
| `operation` | sim | `CREATE`, `UPDATE`, `DELETE` (`TipoOperacao`) |
| `source` | sim | `BD1` ou `BD2` (`Origem`) |
| `data` | sim | **string** contendo o JSON do DTO completo (como no tutorial). Em `DELETE`, o DTO com `excluido = true` |
| `timestamp` | sim | instante da publicação (ISO-8601 UTC) |
| `eventId` | **novo** | UUID; chave de idempotência |
| `schemaVersion` | **novo** | inteiro, começa em 1 |

Canal: **`crud-channel`** (constante `CanalRedis.CRUD`). Serialização: Gson (`GsonFactory`).

## 3. Garantias e regras

1. **Atomicidade local (Outbox)** — o evento é gravado na mesma transação da escrita (desktop) ou, na API,
   publicado logo após salvar e guardado no `outbox` em caso de falha. Nenhuma escrita é "esquecida".
2. **Entrega pelo menos uma vez** — Pub/Sub não guarda mensagem para assinante offline; por isso o
   integrador precisa estar no ar, e o outbox reenvia o que falhou. Duplicatas são possíveis → idempotência.
3. **Idempotência** — o integrador marca cada `eventId` processado com uma chave própria no Redis:
   `SET canteiro:sync:evt:{eventId} 1 NX EX 604800` (7 dias). Se o `SET` não gravar (chave já existe),
   o evento é repetido e é descartado.
4. **Conflito: última escrita vence (LWW)** — aplica o evento só se `data.atualizadoEm` for **maior** que o
   `atualizadoEm` do registro no destino (ou se o registro não existir). Empate → vence `BD2` (escritório).
   Registrar no log toda vez que um evento for descartado por LWW.
5. **Sem eco** — o integrador escreve direto no banco destino (sem passar pelos services), portanto essas
   escritas **não** geram novo evento. No desktop isso é o `RepositorioBase.aplicarRemoto(...)`.
6. **Ordem** — eventos da mesma entidade podem chegar fora de ordem; o LWW resolve. Referências a pais ainda
   inexistentes (ex.: Etapa antes da Obra) vão para a fila de reprocessamento (item 7).
7. **Reprocessamento** — falha ao aplicar (banco destino fora, FK ausente) → `LPUSH canteiro:sync:retry`
   com contador de tentativas; um worker do integrador consome com *backoff* (1 s, 5 s, 30 s, 2 min, 10 min);
   após 5 tentativas → `canteiro:sync:dlq` (mensagens mortas, inspecionáveis).

## 4. Transformações (o coração do integrador)

| Entidade | BD1 → BD2 (SQLite → Mongo) | BD2 → BD1 (Mongo → SQLite) |
|---|---|---|
| `Alvara` | atualiza o **subdocumento** `obras.alvara` do documento da obra `data.obraId` (`$set`); DELETE → `$set alvara.excluido = true` (o subdocumento fica, para o LWW continuar tendo `atualizadoEm` com que comparar) | upsert na tabela `alvara` |
| demais | upsert do documento na coleção correspondente | upsert na tabela correspondente via `aplicarRemoto` |
| `Consumo` | `BigDecimal` → `Decimal128` | `Decimal128` → `BigDecimal` |

Interfaces no integrador:

```java
interface Transformador<D> { Object paraDestino(D dto); }          // um por entidade e sentido
interface Aplicador { ResultadoAplicacao aplicar(EventoSincronizacao e); } // AplicadorSqlite, AplicadorMongo
```

`AplicadorMongo` usa o MongoDB Java Driver (sync) diretamente; `AplicadorSqlite` usa os repositórios de
`persistencia-orm` apontando para o **mesmo arquivo SQLite do desktop** (o integrador roda na máquina do canteiro).

## 5. Entregas por etapa

| Item | Etapa 1 | Etapa 2 |
|---|---|---|
| `EventoSincronizacao`, enums, `GsonFactory` (comum) | ✅ | — |
| Outbox SQLite + `PublicadorOutbox` (desktop) | ✅ | — |
| `PublicadorEventos` + outbox Mongo com reenvio agendado (api) | ✅ | — |
| Integrador: `RedisListenerServer` que assina `crud-channel`, desserializa e loga | ✅ (paridade com o tutorial) | — |
| Transformadores, aplicadores, LWW, idempotência, retry/DLQ | — | ✅ |
| Diagrama de sequência das operações de integração | ✅ (seção 4) | atualizar |

## 6. Testes

- Etapa 1: serialização round-trip do evento; `PublicadorOutbox`/`PublicadorEventos` com fakes.
- Etapa 2: transformadores (tabela §4), LWW (mais novo/mais velho/empate), idempotência (evento duplicado),
  retry (falha → fila → sucesso), e um teste de ponta a ponta com Testcontainers (Redis + Mongo) no perfil `integracao`.
