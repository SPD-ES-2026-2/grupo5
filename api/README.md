# `api` — API RESTful do escritório

Módulo Spring Boot que expõe o diário de obra para o escritório: cadastro de obras, alvarás, etapas,
ocorrências, funcionários, alocações, materiais e consumos, gravados no **MongoDB** com Spring Data MongoDB
(ODM). As regras de domínio não são reescritas aqui: os serviços chamam as classes puras de `comum`
(`RegrasObra`, `RegrasEtapa`, `RegrasAlocacao`, `RegrasConsumo`, `CalculadoraResumoObra` etc.), as mesmas
usadas pelo desktop. Cada escrita publica um evento de sincronização no Redis (canal `crud-channel`,
`origem = BD2`), consumido pelo integrador.

| Item | Versão (BOM do Spring Boot) |
|---|---|
| Spring Boot | 4.1.3 (Spring Framework 7.0, Jackson 3) |
| Spring Data MongoDB / driver | 5.1.x / 5.8.x |
| Lettuce | 7.5.x |
| springdoc-openapi | 3.1.1 |

## Estrutura

```
api/src/main/java/br/ufg/inf/canteiro/api/
├── CanteiroApiApplication   ponto de entrada
├── documento/   @Document: ObraDocumento (+ AlvaraEmbutido), EtapaDocumento, OcorrenciaDocumento,
│                FuncionarioDocumento, AlocacaoDocumento, MaterialDocumento, ConsumoDocumento,
│                EventoPendente (outbox); DocumentoBase com id, criadoEm, atualizadoEm, excluido
├── repositorio/ MongoRepository<…, String> com consultas derivadas (sempre filtrando excluido = false)
├── mapper/      documento ↔ DTO de comum
├── servico/     regras (via comum), exclusão lógica e em cascata, publicação de eventos
├── web/         controladores REST, request records (Bean Validation) e ControladorErros (RFC 9457)
├── evento/      PublicadorEventos, CanalRedisLettuce e OutboxMongo (reenvio agendado)
└── config/      MongoConfig (Decimal128, java.time), IndicesMongo, relógio, agendamento, OpenAPI
```

Fluxo de uma escrita: `controlador → request record → DTO de comum → serviço (regras de comum, unicidade)
→ repositório → PublicadorEventos`. Respostas são os DTOs de `comum`.

## Modelo documental

Banco `canteiro`. O `_id` de cada documento é o UUID do domínio, gerado por quem cria o registro (o `POST`
aceita um `id` opcional; sem ele, o servidor gera). Os campos têm os mesmos nomes dos DTOs.

| Coleção | Conteúdo | Índices |
|---|---|---|
| `obras` | obra com **`alvara` embutido** (subdocumento 1:1) | único parcial `alvara.numero` (onde `alvara.excluido = false`) |
| `etapas` | etapa com `obraId` | `obraId`; único parcial (`obraId`, `ordem`) onde `excluido = false` |
| `ocorrencias` | ocorrência com `etapaId` | `etapaId` |
| `funcionarios` | funcionário | único parcial `cpf` onde `excluido = false` |
| `alocacoes` | vínculo funcionário ↔ obra (N:M) | `funcionarioId`, `obraId` |
| `materiais` | material (`custoUnitario` em `Decimal128`) | — |
| `consumos` | vínculo material ↔ etapa (N:M), com o custo copiado na data | `materialId`, `etapaId` |
| `outbox` | `EventoPendente`: eventos que não chegaram ao Redis | `criadoEm` |

**Por que só o alvará é embutido** (`docs/07-decisoes.md`, D4 e D5): o alvará é 1:1, pequeno, sempre lido
junto com a obra e nunca consultado sozinho, então embutir evita uma coleção e uma consulta a mais. Etapas,
ocorrências, alocações e consumos crescem sem limite, são editados isoladamente (inclusive pelo canteiro, ao
mesmo tempo) e são consultados pelos dois lados das relações N:M; embuti-los geraria documentos grandes e
conflitos de escrita no documento da obra, por isso ficam em coleções próprias, referenciados por id.

O subdocumento `alvara` guarda os campos comuns do domínio (`id`, `criadoEm`, `atualizadoEm`, `excluido`)
porque o alvará é uma entidade sincronizada com o SQLite. Excluir o alvará marca `alvara.excluido = true`;
`PUT` sobre um alvará ativo mantém o `id` (D10).

**Unicidade** (D9): os índices únicos são parciais (valem só para registros não excluídos), criados por
`IndicesMongo` ao subir e, se o MongoDB estiver fora, tentados de novo a cada minuto. O serviço verifica
antes de gravar e responde **422** com mensagem clara; se duas gravações concorrentes escaparem da
verificação, o índice dispara e a resposta é **409**.

**Exclusão** é sempre lógica. Excluir uma obra exclui em cascata etapas (com suas ocorrências e consumos),
alocações e alvará, publicando um evento `DELETE` por registro. Funcionário com alocações e material com
consumos não podem ser excluídos (422): inative o funcionário.

## Endpoints

Prefixo `/api`. Documentação interativa em <http://localhost:8080/swagger-ui.html> (OpenAPI em
`/v3/api-docs`). Exemplos de chamada para todos os endpoints: [`docs/api/canteiro.http`](../docs/api/canteiro.http).

| Método | Rota | Descrição | Sucesso |
|---|---|---|---|
| GET | `/obras?status=&nome=` | lista obras (filtros opcionais, ordem por nome) | 200 |
| POST | `/obras` | cria obra (`status` padrão `PLANEJADA`) | 201 + `Location` |
| GET / PUT / DELETE | `/obras/{id}` | detalhe / atualiza (inclui transição de status) / exclui em cascata | 200 / 200 / 204 |
| GET | `/obras/{id}/resumo` | `ResumoObraDTO` calculado por `CalculadoraResumoObra` | 200 |
| GET / PUT / DELETE | `/obras/{id}/alvara` | alvará 1:1 (PUT cria ou substitui) | 200 / 200 / 204 |
| GET / POST | `/obras/{obraId}/etapas` | etapas da obra (por `ordem`) / nova etapa | 200 / 201 |
| GET / PUT / DELETE | `/etapas/{id}` | etapa (`status` derivado do percentual) | 200 / 200 / 204 |
| GET / POST | `/etapas/{etapaId}/ocorrencias` | ocorrências (mais recentes primeiro) | 200 / 201 |
| GET / PUT / DELETE | `/ocorrencias/{id}` | ocorrência | 200 / 200 / 204 |
| GET / POST | `/etapas/{etapaId}/consumos` | consumos da etapa | 200 / 201 |
| GET / PUT / DELETE | `/consumos/{id}` | consumo (custo copiado do material) | 200 / 200 / 204 |
| GET / POST | `/funcionarios?ativo=` | funcionários | 200 / 201 |
| GET / PUT / DELETE | `/funcionarios/{id}` | funcionário | 200 / 200 / 204 |
| GET | `/funcionarios/{id}/alocacoes` | obras do funcionário (N:M, lado funcionário) | 200 |
| GET / POST | `/obras/{obraId}/alocacoes` | equipe da obra (N:M, lado obra) | 200 / 201 |
| GET / PUT / DELETE | `/alocacoes/{id}` | alocação | 200 / 200 / 204 |
| GET / POST | `/materiais` | materiais | 200 / 201 |
| GET / PUT / DELETE | `/materiais/{id}` | material | 200 / 200 / 204 |

Convenções de corpo:

- JSON em camelCase; datas `LocalDate` como `"2026-12-01"`, instantes como `"2026-12-01T17:30:00Z"`;
  valores monetários e quantidades como número (`36.90`).
- `criadoEm`, `atualizadoEm` e `excluido` enviados pelo cliente são ignorados; o servidor controla.
- O id do pai (`obraId`, `etapaId`) vem da rota e não muda no `PUT`.
- `consumo.custoUnitarioNaData` é copiado do material no lançamento e só muda se o `materialId` mudar.

## Erros

Todas as respostas de erro seguem a RFC 9457 (`application/problem+json`):

| Situação | Status | `title` |
|---|---|---|
| Bean Validation ou `ValidacaoException` de `comum` | 400 | `Dados inválidos` (+ `erros`) |
| JSON malformado, data/enum/número em formato inválido | 400 | `Corpo da requisição inválido` |
| Registro inexistente ou excluído | 404 | `Recurso não encontrado` (+ `entidade`, `id`) |
| Regra de negócio (transição, sobreposição, CPF repetido…) | 422 | `Regra de negócio violada` |
| Índice único violado em gravações concorrentes | 409 | `Conflito` |
| MongoDB indisponível | 503 | `Banco de dados indisponível` |

```json
{
  "type": "about:blank",
  "title": "Dados inválidos",
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/api/obras",
  "erros": { "nome": "deve ter entre 3 e 120 caracteres", "uf": "deve ter duas letras maiúsculas (ex.: GO)" }
}
```

```json
{
  "type": "about:blank",
  "title": "Regra de negócio violada",
  "status": 422,
  "detail": "A obra só pode ser concluída quando todas as etapas estiverem concluídas.",
  "instance": "/api/obras/3f6b2c1e-8a4d-4c2b-9e7f-1a2b3c4d5e01"
}
```

## Eventos e outbox

Depois de cada gravação o serviço monta um `EventoSincronizacao` de `comum` (`CREATE`, `UPDATE` ou `DELETE`,
com o DTO completo serializado pelo Gson de `comum`) e o publica no canal `crud-channel` com Lettuce.

- A conexão com o Redis é preguiçosa: a API sobe mesmo com o Redis fora do ar.
- Se a publicação falhar, o evento vai para a coleção `outbox`; `OutboxMongo` tenta reenviar a cada 15 s,
  na ordem de criação, e apaga os que forem publicados.
- Um `PUBLISH` sem nenhum assinante (integrador fora do ar) também conta como falha (`SemAssinantesException`):
  o Redis Pub/Sub não guarda a mensagem, então ela espera no `outbox` até o integrador voltar.
- O que vem do canteiro é gravado no MongoDB pelo integrador (módulo `persistencia-odm`) no mesmo formato que o
  Spring Data usa, então os `GET` da API já mostram esses registros.
- A falha de publicação nunca faz a requisição HTTP falhar.

## Como executar

```bash
docker compose up -d                 # na raiz: MongoDB (27017) e Redis (6379)
mvn -pl api spring-boot:run          # API em http://localhost:8080
```

Sem MongoDB a aplicação sobe do mesmo jeito; as rotas respondem 503 até o banco voltar e os índices são
criados assim que ele estiver acessível.

## Configuração

Em `src/main/resources/application.yml`:

| Propriedade | Padrão | Uso |
|---|---|---|
| `spring.mongodb.uri` | `mongodb://localhost:27017/canteiro?serverSelectionTimeoutMS=5000` (variável `CANTEIRO_MONGO_URI`) | conexão com o MongoDB (chave do Boot 4) |
| `canteiro.redis.url` | `redis://localhost:6379` (variável `CANTEIRO_REDIS_URL`) | Redis para os eventos |
| `canteiro.redis.tempo-limite` | `2s` | tempo-limite de conexão e comandos |
| `canteiro.redis.espera-apos-falha` | `10s` | intervalo mínimo entre tentativas de reconexão |
| `canteiro.outbox.intervalo` | `15s` | reenvio do outbox |
| `canteiro.mongo.intervalo-indices` | `60s` | nova tentativa de criar os índices |
| `canteiro.fuso-horario` | `America/Sao_Paulo` | define "hoje" nas regras (instantes continuam em UTC) |
| `server.port` | `8080` | porta HTTP |
| `springdoc.swagger-ui.path` | `/swagger-ui.html` | Swagger UI |

## Testes

```bash
mvn -B -pl api verify                # testes unitários e de fatia, sem Docker; relatório JaCoCo
mvn -B -pl api -Pintegracao verify   # inclui repositórios com Testcontainers (requer Docker)
```

Cobertura em `api/target/site/jacoco/index.html`.

| Classe de teste | Tipo | Testes |
|---|---|---|
| `ObraServicoTest` | serviço (Mockito): CRUD, filtros, transições de status, cascata, resumo | 17 |
| `EtapaServicoTest` | serviço: datas dentro da obra, ordem única, status derivado | 11 |
| `AlocacaoServicoTest` | serviço: vínculos, sobreposição de períodos, funcionário inativo | 11 |
| `AlvaraServicoTest` | serviço: criar, substituir mantendo id, número único, exclusão lógica | 9 |
| `ConsumoServicoTest` | serviço: cópia do custo, troca de material, data futura | 8 |
| `FuncionarioServicoTest` | serviço: CPF único, bloqueio de exclusão com alocações | 7 |
| `MaterialServicoTest` | serviço: nome único, bloqueio de exclusão com consumos | 6 |
| `OcorrenciaServicoTest` | serviço: validação e etapa fixa no PUT | 4 |
| `ObraControladorTest` | `@WebMvcTest`: status, `Location`, `ProblemDetail` 400/404/409/422/503 | 14 |
| `DemaisControladoresTest` | `@WebMvcTest`: rotas aninhadas dos demais recursos | 11 |
| `MappersTest` | documento ↔ DTO, incluindo alvará embutido | 3 |
| `MapeamentoMongoTest` | conversão: `alvara.id` não vira `_id`, `Decimal128` | 3 |
| `IndicesMongoTest` | índices parciais e nova tentativa com o banco fora | 2 |
| `PublicadorEventosTest` | evento `BD2`; falha do Redis grava no outbox | 4 |
| `OutboxMongoTest` | reenvio e remoção, parada na primeira falha, MongoDB fora | 3 |
| `CanalRedisLettuceTest` | Redis inacessível falha rápido, sem derrubar a API | 1 |
| `CanteiroApiApplicationTest` | contexto sobe sem MongoDB e sem Redis | 1 |
| **Total** (`mvn -pl api verify`) | | **115** |
| `RepositoriosMongoTest` | `@DataMongoTest` + Testcontainers (tag `integracao`) | 5 |
| `CanalRedisLettuceIntegracaoTest` | `PUBLISH` sem assinantes lança `SemAssinantesException`; com assinante entrega (tag `integracao`) | 1 |

Cobertura de linhas (JaCoCo, `mvn -pl api verify`):

| Pacote | Linhas | Ramos |
|---|---|---|
| `servico` | 98,4% | 97,4% |
| `mapper` | 100% | — |
| `config` | 98,0% | 50,0% |
| `documento` | 92,2% | — |
| `evento` | 84,9% | 57,1% |
| `web` | 86,5% | 50,0% |
| **Total** | **93,9%** | **83,3%** |
