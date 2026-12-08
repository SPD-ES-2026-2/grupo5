# Spec — Módulo `persistencia-odm` (MongoDB Java Driver)

Mapeamento objeto-documento usado pelo **integrador** para escrever no MongoDB do escritório (BD2). A API
continua com Spring Data MongoDB; este módulo existe porque o integrador é um processo Java simples, sem Spring
(ver decisão D16 em `docs/07-decisoes.md`).

## Pacote

```
br.ufg.inf.canteiro.odm
├── Colecoes                nome da coleção de cada entidade (obras, etapas, ...); o alvará não tem coleção própria
├── ConversorDocumentos     DTO (record de comum) ↔ org.bson.Document, por reflexão sobre os componentes do record
├── AplicadorMongo          implementação de Aplicador (comum) para o BD2
└── ProvedorAplicadorMongo  ProvedorAplicador registrado em META-INF/services (ServiceLoader)
```

Dependências: `comum`, `org.mongodb:mongodb-driver-sync` (mesma versão que o BOM do Spring Boot usa na `api`),
`slf4j-api`. O módulo entra no `integrador` como dependência `runtime`; nenhum outro módulo depende dele.

## Formato do documento — igual ao do Spring Data

| DTO | Documento |
|---|---|
| `id` | `_id` (texto, o mesmo UUID) |
| `Instant` | `Date` (milissegundos) |
| `LocalDate` | `Date` à meia-noite UTC (como o conversor padrão do Spring Data) |
| `BigDecimal` | `Decimal128`, sem perder casas |
| enum | nome (`EM_ANDAMENTO`) |
| `null` | campo omitido |
| `AlvaraDTO` | subdocumento `alvara` dentro da obra, com `id` (não `_id`) e **sem** `obraId` |

Na leitura, campos ausentes viram `null`, zero ou `false`, e decimal gravado como texto também é aceito.

## `AplicadorMongo` — regras

| Evento (origem `BD1`) | Ação |
|---|---|
| entidade com coleção própria | `updateOne({_id, atualizadoEm < remoto}, {$set: campos, $unset: nulos})`; se nada casou, `insertOne`; chave duplicada no `insertOne` = o documento existe e é mais novo ou igual → `DESCARTADO_LWW` |
| `Alvara` | `updateOne` na obra `data.obraId` com `$set alvara` se o alvará embutido for mais antigo (ou não existir); obra inexistente → falha **recuperável** (a obra ainda vai chegar) |
| exclusão | é uma atualização com `excluido = true` (exclusão lógica, o documento fica) |
| índice único violado (ex.: mesma ordem de etapa) | falha **recuperável** |
| origem `BD2`, dados ilegíveis, sem `id` ou `atualizadoEm` | falha **definitiva** |
| MongoDB fora do ar | falha **recuperável** |

O `$set` campo a campo (em vez de substituir o documento) preserva o subdocumento `alvara` ao atualizar a obra e
os campos que só a API grava (`_class`). O empate de `atualizadoEm` fica com o escritório, como no SQLite.

## Configuração

| Propriedade | Variável | Padrão |
|---|---|---|
| `canteiro.mongo.uri` | `CANTEIRO_MONGO_URI` | `mongodb://localhost:27017/canteiro?serverSelectionTimeoutMS=5000` |

O banco é o da URI (padrão `canteiro`, o mesmo da API).

## Testes

- `ConversorDocumentosTest` — ida e volta das 8 entidades, formato do Spring Data, `Decimal128`, alvará embutido,
  campos ausentes, coleções.
- `ProvedorAplicadorMongoTest` — `ServiceLoader`, precedência propriedade → variável → padrão, recusa evento do BD2.
- `AplicadorMongoIntegracaoTest` (tag `integracao`, MongoDB em contêiner) — formato gravado, LWW, preservação do
  alvará, `$unset` de nulos, exclusão lógica, alvará sem obra, índice único.
