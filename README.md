# Canteiro — Diário de Obra com sincronização offline

> Trabalho em grupo (Grupo 5) — INF/UFG. Arquitetura: **Desktop MVC+CRUD+ORM** (JavaFX, ORMLite, SQLite) ·
> **API RESTful+ODM** (Spring Boot, MongoDB) · **Integrador de entidades** (Redis, Lettuce, Pub/Sub).

O mestre de obras registra o dia a dia do canteiro (etapas, ocorrências, equipe, consumo de materiais)
num aplicativo desktop que funciona **sem internet**, gravando em SQLite. No escritório, o engenheiro acompanha
todas as obras por uma **API REST** sobre MongoDB. Os dois lados editam os mesmos dados; o **integrador**
sincroniza as alterações nos dois sentidos via Redis Pub/Sub quando há conexão.

## Documentação

| Seção | Documento |
|---|---|
| 1 — Introdução | [docs/01-introducao.md](docs/01-introducao.md) |
| 2 — Plano | [docs/02-plano.md](docs/02-plano.md) |
| 4 — Modelagem | [docs/04-modelagem.md](docs/04-modelagem.md) |
| 5 — Instalação, execução e documentação de código | [docs/05-instalacao-e-execucao.md](docs/05-instalacao-e-execucao.md) |
| 6 — Testes unitários | [docs/06-testes.md](docs/06-testes.md) |
| Decisões arquiteturais | [docs/07-decisoes.md](docs/07-decisoes.md) |
| Roteiro de demonstração da sincronização | [docs/08-demonstracao.md](docs/08-demonstracao.md) |
| Especificações técnicas | [docs/specs/](docs/specs/) |
| Relatório técnico do sistema (PDF) | [docs/relatorio-tecnico-do-sistema.pdf](docs/relatorio-tecnico-do-sistema.pdf) |
| Relatórios individuais | [docs/relatorios/](docs/relatorios/) · [PDFs](docs/relatorios/pdf/) |

## Início rápido

```bash
docker compose up -d          # MongoDB + Redis
mvn clean install             # compila e roda os testes
mvn -pl api spring-boot:run   # API em http://localhost:8080/api
mvn -pl desktop javafx:run    # aplicação desktop
mvn -pl integrador exec:java  # integrador: sincroniza SQLite ↔ MongoDB
```

Requisitos: JDK 21, Maven 3.9+, Docker. Detalhes em [docs/05-instalacao-e-execucao.md](docs/05-instalacao-e-execucao.md).

## Módulos

| Módulo | Responsabilidade |
|---|---|
| `comum` | DTOs, enums, regras de domínio e contrato de eventos compartilhados |
| `persistencia-orm` | Mapeamento ORMLite/SQLite, DAOs e outbox |
| `persistencia-odm` | Mapeamento objeto-documento com o driver do MongoDB, usado pelo integrador |
| `desktop` | Aplicação JavaFX (MVC) |
| `api` | API REST Spring Boot + MongoDB |
| `testes-e2e` | Testes ponta a ponta da sincronização (Redis e MongoDB em contêineres) |
| `integrador` | Sincronização bidirecional via Redis Pub/Sub: idempotência, última escrita vence, reprocessamento e mensagens mortas |
