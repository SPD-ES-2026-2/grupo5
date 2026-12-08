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
2. **Entrega pelo menos uma vez** — Pub/Sub não guarda mensagem para assinante offline. Por isso quem publica
   olha a resposta do `PUBLISH` (número de assinantes que receberam): **`0` significa que o integrador está fora
   do ar**, e o evento é tratado como não entregue — continua no outbox (desktop: a rodada para e a barra mostra
   "Integrador offline"; API: `SemAssinantesException`, o evento fica no outbox do MongoDB). Quando o integrador
   volta, o reenvio entrega tudo. Duplicatas são possíveis → idempotência.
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
7. **Reprocessamento** — falha **recuperável** ao aplicar (banco destino fora, pai ainda inexistente, obra do
   alvará ainda não chegou) → o integrador agenda nova tentativa no *sorted set* `canteiro:sync:retry`
   (`ZADD`, *score* = instante da próxima tentativa em ms; o item guarda a mensagem, o número de falhas e o
   último erro). A cada 1 s o integrador retira os itens vencidos (`ZRANGEBYSCORE` + `ZREM`, só processa quem
   conseguiu remover) e reaplica. Esperas: 1 s, 5 s, 30 s, 2 min, 10 min — ou seja, a tentativa original mais 5
   reprocessamentos. Esgotadas as tentativas, ou em falha **definitiva** (dados ilegíveis, evento sem `id` ou
   `atualizadoEm`, origem errada) ou mensagem inválida → `LPUSH canteiro:sync:dlq` (mensagens mortas, com erro e
   instante), que podem ser listadas e reenviadas por comando (§7).
8. **Ordem de processamento** — as mensagens do canal e os reprocessamentos rodam numa **única thread**
   (`integrador-sincronizacao`): o receptor do Lettuce só enfileira a mensagem e retorna, sem bloquear a conexão,
   e os eventos são aplicados na ordem em que chegaram.
9. **Aviso ao usuário do canteiro** — cada registro aplicado no SQLite pelo integrador grava, na mesma transação,
   uma linha em `recebimento_remoto` (entidade, id, excluído, instante). O desktop consulta essa tabela a cada
   3 s e mostra "N alterações recebidas do escritório · Atualizar tela"; as telas abertas não são recarregadas
   sozinhas, para não atrapalhar quem está preenchendo um formulário.

## 4. Aplicadores e transformações (o coração do integrador)

O integrador não conhece os bancos. A interface fica em `comum` (pacote `sincronizacao`) e cada módulo de
persistência fornece a sua implementação, descoberta com `java.util.ServiceLoader`:

```java
public interface Aplicador extends AutoCloseable {
    Origem banco();                                       // banco em que este aplicador escreve
    ResultadoAplicacao aplicar(EventoSincronizacao e);    // APLICADO ou DESCARTADO_LWW; FalhaAplicacaoException
}
public interface ProvedorAplicador {                      // META-INF/services/...ProvedorAplicador
    Origem banco();
    Aplicador criar(Properties configuracao);
}
```

| Aplicador | Módulo | Banco | Configuração |
|---|---|---|---|
| `AplicadorSqlite` | `persistencia-orm` | BD1 (SQLite do canteiro) | `canteiro.db.url` — o **mesmo arquivo** do desktop (o integrador roda na máquina do canteiro) |
| `AplicadorMongo` | `persistencia-odm` | BD2 (MongoDB do escritório) | `canteiro.mongo.uri` ou variável `CANTEIRO_MONGO_URI` (padrão `mongodb://localhost:27017/canteiro`) |

Os dois módulos entram no `integrador` como dependências `runtime`: basta estarem no classpath. O evento de
origem `X` é entregue ao aplicador do banco oposto (`source.oposta()`).

| Entidade | BD1 → BD2 (SQLite → Mongo) | BD2 → BD1 (Mongo → SQLite) |
|---|---|---|
| `Alvara` | atualiza o **subdocumento** `alvara` (com `id`, sem `obraId`) do documento da obra `data.obraId` (`$set`); DELETE → o subdocumento fica com `excluido = true`, para o LWW continuar tendo `atualizadoEm` com que comparar. Obra ainda inexistente → falha recuperável | upsert na tabela `alvara` |
| demais | upsert do documento na coleção correspondente (`_id` = `id`) | upsert na tabela correspondente via `RepositorioBase.aplicarRemoto` (sem outbox) |
| tipos | `Instant` e `LocalDate` → `Date` (a data à meia-noite UTC), `BigDecimal` → `Decimal128`, enum → nome; campos nulos são omitidos — o mesmo formato que o Spring Data grava, então a API lê o que o integrador escreveu | o inverso, pelos DTOs de `comum` |

LWW nos dois aplicadores, sem condição de corrida:

- **SQLite:** aplica se `remoto.atualizadoEm >= local.atualizadoEm` (o evento veio do escritório, então o empate é dele).
- **MongoDB:** `updateOne` com filtro `{_id, atualizadoEm < remoto}` (`$set` dos campos e `$unset` dos nulos,
  preservando o subdocumento `alvara` e o `_class` do Spring); se não casou, `insertOne`; chave duplicada no
  `insertOne` significa que o documento existe e é mais novo ou igual → `DESCARTADO_LWW` (empate fica com o escritório).

## 5. Entregas por etapa

| Item | Etapa 1 | Etapa 2 |
|---|---|---|
| `EventoSincronizacao`, enums, `GsonFactory` (comum) | ✅ | — |
| Outbox SQLite + `PublicadorOutbox` (desktop) | ✅ | `PUBLISH` sem assinantes = não entregue; "Integrador offline"; aviso de alterações recebidas |
| `PublicadorEventos` + outbox Mongo com reenvio agendado (api) | ✅ | `PUBLISH` sem assinantes = não entregue |
| Integrador: `RedisListenerServer` que assina `crud-channel`, desserializa e loga | ✅ (paridade com o tutorial) | — |
| SPI `Aplicador`/`ProvedorAplicador` (comum) | — | ✅ |
| `AplicadorSqlite` + `recebimento_remoto` (persistencia-orm) | — | ✅ |
| `AplicadorMongo` + conversor documento ↔ DTO (persistencia-odm) | — | ✅ |
| Processador com LWW, idempotência, reprocessamento e mensagens mortas (integrador) | — | ✅ |
| Testes ponta a ponta (testes-e2e) | — | ✅ |
| Diagrama de sequência das operações de integração | ✅ (seção 4) | atualizado |

## 6. Testes

- Etapa 1: serialização round-trip do evento; `PublicadorOutbox`/`PublicadorEventos` com fakes.
- Etapa 2:
  - `integrador`: processador com aplicadores e fila falsos (aplicado, LWW, duplicado, falha recuperável →
    fila → sucesso, falha definitiva → mortas, tentativas esgotadas), política de esperas, carregamento pelo
    `ServiceLoader`; fila no Redis real (perfil `integracao`).
  - `persistencia-orm`: `AplicadorSqlite` (LWW mais novo/mais velho/empate, sem outbox, recebimento registrado).
  - `persistencia-odm`: conversor (tabela §4) e `AplicadorMongo` contra MongoDB real (perfil `integracao`).
  - `testes-e2e`: desktop → outbox → Redis → integrador → MongoDB e o inverso, integrador fora do ar, conflito,
    duplicata e evento fora de ordem, com Redis e MongoDB em contêineres (perfil `integracao`).

## 7. Operação do integrador

```bash
mvn -pl integrador exec:java                                       # assina o crud-channel e aplica os eventos
mvn -pl integrador exec:java -Dcanteiro.db.url=jdbc:sqlite:/caminho/canteiro.sqlite \
    -Dcanteiro.mongo.uri=mongodb://localhost:27017/canteiro -Dcanteiro.redis.url=redis://localhost:6379
mvn -pl integrador exec:java -Dexec.args=mensagens-mortas          # lista as mensagens mortas
mvn -pl integrador exec:java -Dexec.args=reprocessar-mortas        # devolve as mortas para a fila de reprocessamento
```

Cada evento gera uma linha de log no formato `[BD1 → BD2] UPDATE Obra id=… — aplicado` (ou `descartado`,
`evento repetido`, `falhou (…); nova tentativa em 5 s`, `enviado para as mensagens mortas`), e a cada minuto
o integrador registra um resumo dos contadores.
