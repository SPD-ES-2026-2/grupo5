# Spec — Módulo `api` (Spring Boot RESTful + MongoDB/ODM)

Pacote base: `br.ufg.inf.canteiro.api`. Depende de `comum`, Spring Boot 4.1.x
(`spring-boot-starter-webmvc`, `-validation`, `-data-mongodb`), Lettuce (publicação de eventos).
Testes: `spring-boot-starter-webmvc-test` (`@WebMvcTest` em `org.springframework.boot.webmvc.test.autoconfigure`),
`spring-boot-starter-data-mongodb-test` (`@DataMongoTest`), `spring-boot-testcontainers` e
`org.testcontainers:testcontainers-mongodb`. No Boot 4 a URI do MongoDB é `spring.mongodb.uri`
(as chaves `spring.data.mongodb.uri`/`host`/`database` ficaram obsoletas). As versões de bibliotecas deste módulo
(Lettuce, Gson, Jackson, driver do MongoDB) são as gerenciadas pelo BOM do Spring Boot (ver D12).

## Camadas

```
api/
├── CanteiroApiApplication
├── documento/     classes @Document (ODM) — ObraDocumento (com AlvaraEmbutido), EtapaDocumento, ...
├── repositorio/   interfaces MongoRepository<..., String> + consultas derivadas
├── mapper/        Documento ↔ DTO de comum
├── servico/       regras (chama comum), soft delete, cascata, publica evento após salvar
├── web/           @RestController por recurso + ControladorErros (@RestControllerAdvice)
├── evento/        PublicadorEventos (Lettuce) + OutboxMongo (falhas de publicação)
└── config/        MongoConfig (conversões), IndicesMongo (índices), relógio, agendamento, OpenAPI
```

## Modelo documental (MongoDB, banco `canteiro`)

| Coleção | Documento | Observações |
|---|---|---|
| `obras` | `ObraDocumento` | **`alvara` embutido** como subdocumento (1:1), ou ausente/`null`; índice único parcial em `alvara.numero` onde `alvara.excluido=false` |
| `etapas` | `EtapaDocumento` | `obraId` indexado; índice único parcial (`obraId`,`ordem`) onde `excluido=false` |
| `ocorrencias` | `OcorrenciaDocumento` | `etapaId` indexado |
| `funcionarios` | `FuncionarioDocumento` | índice único parcial em `cpf` onde `excluido=false` |
| `alocacoes` | `AlocacaoDocumento` | `funcionarioId`, `obraId` indexados |
| `materiais` | `MaterialDocumento` | — |
| `consumos` | `ConsumoDocumento` | `materialId`, `etapaId` indexados; valores `Decimal128` |
| `outbox` | `EventoPendente` | eventos cuja publicação no Redis falhou |

`_id` = o UUID do domínio (`@Id String id`). Nomes de campos em camelCase, iguais aos DTOs.

O subdocumento `alvara` carrega os mesmos campos comuns do domínio (`id`, `criadoEm`, `atualizadoEm`,
`excluido`). **Excluir o alvará não remove o subdocumento**: marca `alvara.excluido = true` (exclusão lógica,
como em todo o sistema); a API trata um alvará excluído como inexistente (GET → 404). `PUT /obras/{id}/alvara`
sobre uma obra com alvará ativo atualiza o alvará mantendo o `id`; sem alvará ativo, cria um novo `id`.
Embutir só o Alvará e referenciar o resto é decisão registrada em `docs/07-decisoes.md`:
etapas/ocorrências crescem sem limite e são editadas isoladamente — embutir geraria documentos grandes e
conflitos de escrita no documento da obra.

## Endpoints (prefixo `/api`)

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| GET | `/obras?status=&nome=` | lista (filtros opcionais) | 200 |
| POST | `/obras` | cria (aceita `id` UUID opcional) | 201 + `Location` |
| GET | `/obras/{id}` | detalhe | 200 |
| PUT | `/obras/{id}` | atualiza (inclui transição de status) | 200 |
| DELETE | `/obras/{id}` | exclusão lógica em cascata | 204 |
| GET | `/obras/{id}/resumo` | `ResumoObraDTO` | 200 |
| GET / PUT / DELETE | `/obras/{id}/alvara` | alvará 1:1 (PUT cria ou substitui) | 200 / 200 / 204 |
| GET / POST | `/obras/{obraId}/etapas` | etapas da obra / nova etapa | 200 / 201 |
| GET / PUT / DELETE | `/etapas/{id}` | etapa | 200 / 200 / 204 |
| GET / POST | `/etapas/{etapaId}/ocorrencias` | ocorrências | 200 / 201 |
| GET / PUT / DELETE | `/ocorrencias/{id}` | ocorrência | 200 / 200 / 204 |
| GET / POST | `/etapas/{etapaId}/consumos` | consumos da etapa | 200 / 201 |
| GET / PUT / DELETE | `/consumos/{id}` | consumo | 200 / 200 / 204 |
| GET / POST | `/funcionarios` (`?ativo=`) | funcionários | 200 / 201 |
| GET / PUT / DELETE | `/funcionarios/{id}` | funcionário | 200 / 200 / 204 |
| GET | `/funcionarios/{id}/alocacoes` | obras do funcionário (N:M, lado funcionário) | 200 |
| GET / POST | `/obras/{obraId}/alocacoes` | equipe da obra (N:M, lado obra) | 200 / 201 |
| GET / PUT / DELETE | `/alocacoes/{id}` | alocação | 200 / 200 / 204 |
| GET / POST | `/materiais` | materiais | 200 / 201 |
| GET / PUT / DELETE | `/materiais/{id}` | material | 200 / 200 / 204 |

- Corpo de resposta: os DTOs de `comum` (JSON camelCase; datas ISO; `BigDecimal` como número). Corpo de
  requisição: *request records* do pacote `web` com os mesmos nomes de campo dos DTOs, sem os campos controlados
  pelo servidor e sem o id do pai (`obraId`/`etapaId`), que vem da rota e não muda no `PUT`.
  Isso difere de propósito do evento de sincronização, em que o Gson grava `BigDecimal` como texto
  (ver `docs/07-decisoes.md`, D11).
- Campos `criadoEm`, `atualizadoEm`, `excluido` enviados pelo cliente são **ignorados** (o servidor controla).
- Validação de formato com Bean Validation nos *request records* do pacote `web` + regras de `comum` no serviço.

## Erros — RFC 9457 (`ProblemDetail`)

| Exceção | Status | Corpo |
|---|---|---|
| `ValidacaoException` / `MethodArgumentNotValidException` | 400 | `ProblemDetail` + propriedade `erros: { campo: mensagem }` |
| `EntidadeNaoEncontradaException` | 404 | `ProblemDetail` |
| `RegraDeNegocioException` | 422 | `ProblemDetail` |
| `DuplicateKeyException` (índice único) | 409 | `ProblemDetail` |
| JSON malformado / parâmetro com tipo inválido | 400 | `ProblemDetail` (+ `erros` quando o campo é identificável) |
| `DataAccessResourceFailureException` (MongoDB fora do ar) | 503 | `ProblemDetail` |

## Publicação de eventos

Após cada escrita bem-sucedida, o serviço chama `PublicadorEventos.publicar(evento)` com `origem = BD2`.
Se o Redis falhar, o evento vai para a coleção `outbox` e um `@Scheduled` (a cada 15 s) tenta de novo.
**Etapa 2:** um `PUBLISH` que chega a **0 assinantes** (integrador fora do ar) também é falha
(`SemAssinantesException`): o Pub/Sub descartaria a mensagem, então ela fica no `outbox` até o integrador voltar.
As escritas que chegam do canteiro são gravadas no MongoDB pelo integrador (`persistencia-odm`) no mesmo formato
de documento do Spring Data, e a API as lê sem adaptação (ver `persistencia-odm.md`).
A falha de publicação **nunca** faz a requisição HTTP falhar.

## Documentação da API

`springdoc-openapi` (versão compatível com o Boot 4) com Swagger UI em `/swagger-ui.html`,
e uma coleção de exemplos `docs/api/canteiro.http` (formato REST Client/IntelliJ) com uma chamada por endpoint.

## Testes mínimos

- Serviços com Mockito (repositórios e publicador mockados): `ObraServicoTest` (cascata, transições),
  `AlocacaoServicoTest`, `ConsumoServicoTest`, `EtapaServicoTest`.
- Controllers com teste de fatia MVC (`@WebMvcTest` ou equivalente no Boot 4): status, `Location`, `ProblemDetail`.
- Mappers: documento ↔ DTO (inclui alvará embutido).
- `PublicadorEventosTest` — falha do Redis grava no outbox.
- `CanalRedisLettuceIntegracaoTest` — `PUBLISH` sem assinantes lança `SemAssinantesException` (Redis real, tag `integracao`).
- Repositórios com Testcontainers MongoDB — somente no perfil Maven `integracao` (tag JUnit `integracao`).
