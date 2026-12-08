# Seção 5 — Instalação, execução e documentação de código

## 5.1 Pré-requisitos

| Ferramenta | Versão | Verificar com |
|---|---|---|
| JDK | 21 | `java -version` |
| Maven | 3.9+ | `mvn -v` |
| Docker + Docker Compose | recente | `docker compose version` |
| (opcional) DB Browser for SQLite, MongoDB Compass, RedisInsight | — | inspeção dos dados |

## 5.2 Instalação

```bash
git clone <url-do-repositorio> canteiro
cd canteiro
docker compose up -d        # MongoDB em localhost:27017, Redis em localhost:6379
mvn clean install           # compila todos os módulos e executa os testes unitários
```

O Compose usa o MongoDB 8 por padrão; para usar o 7, defina a versão ao subir:
`CANTEIRO_MONGO_VERSAO=7 docker compose up -d`.

## 5.3 Execução

| Componente | Comando | Observações |
|---|---|---|
| API | `mvn -pl api spring-boot:run` | http://localhost:8080/api · Swagger em `/swagger-ui.html` |
| API (jar) | `java -jar api/target/canteiro-api-1.0.0-SNAPSHOT.jar` | jar executável gerado pelo `mvn install` |
| Desktop | `mvn -pl desktop javafx:run` | banco em `~/.canteiro/canteiro.sqlite` |
| Integrador | `mvn -pl integrador exec:java` | assina `crud-channel` e aplica cada evento no banco oposto (SQLite ↔ MongoDB) |
| Integrador — mensagens mortas | `mvn -pl integrador exec:java -Dexec.args=mensagens-mortas` | lista os eventos que esgotaram as tentativas |
| Integrador — reprocessar mortas | `mvn -pl integrador exec:java -Dexec.args=reprocessar-mortas` | devolve as mensagens mortas para a fila de reprocessamento |

### Configuração

| Propriedade | Padrão | Onde |
|---|---|---|
| `canteiro.db.url` | `jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite` | desktop, integrador (`-D...`) — os dois precisam apontar para o **mesmo arquivo** |
| `canteiro.mongo.uri` | `mongodb://localhost:27017/canteiro` | integrador (`-D...`; variável `CANTEIRO_MONGO_URI`) — o mesmo banco da API |
| `canteiro.redis.url` | `redis://localhost:6379` | desktop, integrador (`-D...`), api (`application.yml`; variável `CANTEIRO_REDIS_URL`) |
| `spring.mongodb.uri` | `mongodb://localhost:27017/canteiro` | api (`application.yml`; variável `CANTEIRO_MONGO_URI`) |

### Roteiro de demonstração

1. Suba Mongo, Redis, a API, o integrador e o desktop.
2. No desktop, crie uma obra com alvará, duas etapas e uma alocação; o log do integrador mostra
   `[BD1 → BD2] CREATE Obra id=… — aplicado` e `GET /api/obras/{id}` já devolve a obra.
3. Pela API, altere o alvará ou uma etapa (arquivo `docs/api/canteiro.http`); o log mostra `[BD2 → BD1] …` e o
   desktop exibe "1 alteração recebida do escritório · Atualizar tela".
4. Pare o integrador (Ctrl+C) e edite algo no desktop: a barra de status mostra "Integrador offline · 1 evento
   pendente". Suba o integrador de novo: o evento é entregue na rodada seguinte do outbox.
5. Pare o Redis (`docker compose stop redis`), registre uma ocorrência no desktop ("Redis offline"); suba o
   Redis de novo e o outbox é publicado automaticamente.
6. Conflito: com o integrador parado, edite a mesma etapa no desktop e, depois, pela API; ao subir o integrador,
   a edição mais recente vence nos dois bancos e o log registra o descarte da mais antiga.

## 5.4 Testes

```bash
mvn test                        # testes unitários (não precisam de Docker)
mvn -Pintegracao verify         # + testes com Testcontainers, inclusive os ponta a ponta (precisam de Docker)
mvn -pl persistencia-orm test   # um módulo só
```

Relatório de cobertura (JaCoCo, gerado no `verify`): `<modulo>/target/site/jacoco/index.html`, um por módulo.

## 5.5 Documentação de código

- **JavaDoc** em todas as classes e métodos públicos dos módulos `comum`, `persistencia-orm`, serviços,
  controllers e integrador; `package-info.java` em cada pacote.
- Gerar: `mvn javadoc:aggregate` → `target/reports/apidocs/index.html`.
- **API REST**: OpenAPI gerado pelo springdoc (Swagger UI) + exemplos em `docs/api/canteiro.http`.
- **Specs técnicas** por módulo em [`docs/specs/`](specs/).

## 5.6 Estrutura do repositório

```
canteiro/
├── comum/              núcleo compartilhado (regras, DTOs, eventos)
├── persistencia-orm/   ORMLite + SQLite (e o aplicador do SQLite usado pelo integrador)
├── persistencia-odm/   driver do MongoDB (aplicador do MongoDB usado pelo integrador)
├── desktop/            JavaFX (MVC)
├── api/                Spring Boot + MongoDB
├── integrador/         Redis Pub/Sub (Lettuce): idempotência, última escrita vence, reprocessamento
├── testes-e2e/         testes ponta a ponta da sincronização (Testcontainers)
├── docs/               documentação (seções 1–6, specs, diagramas)
├── docker-compose.yml
└── pom.xml
```
