# Seção 2 — Plano

## 2.1 Objetivo geral

Construir um sistema de diário de obra composto por uma aplicação desktop offline (JavaFX + ORMLite + SQLite)
e uma API REST central (Spring Boot + MongoDB), integradas por um middleware de sincronização bidirecional
baseado em Redis Pub/Sub, aplicando corretamente os conceitos de ORM, ODM e integração de entidades.

## 2.2 Objetivos específicos

1. Modelar o domínio com relações **1:1** (Obra–Alvará), **1:N** (Obra–Etapa, Etapa–Ocorrência) e
   **N:M** com atributos (Funcionário–Obra via Alocação, Material–Etapa via Consumo).
2. Implementar o **mapeamento objeto-relacional** com ORMLite: chaves estrangeiras, coleções estrangeiras,
   tabelas associativas, persisters customizados e transações.
3. Implementar a aplicação desktop no padrão **MVC** com CRUD completo de todas as entidades.
4. Implementar o **mapeamento objeto-documento** com Spring Data MongoDB, contrastando subdocumento
   embutido (Alvará) com referências (demais relações).
5. Expor o domínio por uma **API RESTful** com status HTTP corretos e erros padronizados (RFC 9457).
6. Centralizar regras de negócio em um núcleo compartilhado (`comum`), reutilizado pelas duas aplicações.
7. Definir o **contrato de eventos** e o padrão *Outbox*, preparando a sincronização da etapa 2.
8. Implementar o **integrador** com Lettuce: idempotência, "última escrita vence", fila de reprocessamento e
   mensagens mortas, com os aplicadores de cada banco fornecidos pelos módulos de persistência (etapa 2).
9. Documentar instalação, execução e código (Markdown + JavaDoc) e cobrir o código com **testes unitários JUnit**.

## 2.3 Tecnologias e ferramentas

| Categoria | Tecnologia | Uso |
|---|---|---|
| Linguagem | Java 21 | todos os módulos |
| Build | Maven 3.9 (multi-módulo) | build, dependências, testes, JavaDoc |
| Interface desktop | JavaFX 21 + FXML + Scene Builder | telas MVC |
| ORM | ORMLite 6.1 | mapeamento objeto-relacional |
| Banco relacional | SQLite 3 (`sqlite-jdbc`) | banco local do canteiro |
| Framework web | Spring Boot 4.1 | API REST |
| ODM | Spring Data MongoDB (API) e MongoDB Java Driver (integrador) | mapeamento objeto-documento |
| Banco de documentos | MongoDB 7/8 | banco central |
| Mensageria | Redis 7 (Pub/Sub, *sorted set*, listas) | barramento de eventos, fila de reprocessamento, mensagens mortas e idempotência |
| Cliente Redis | Lettuce 6.7 | publicação e assinatura |
| JSON | Gson (eventos), Jackson (API) | serialização |
| Testes | JUnit (Jupiter 6), AssertJ, Mockito, Testcontainers | testes unitários e de integração |
| Cobertura | JaCoCo | relatório de cobertura |
| Documentação | Markdown, Mermaid, PlantUML, JavaDoc, springdoc-openapi | documentação |
| Infraestrutura local | Docker Compose | MongoDB e Redis |
| Versionamento | Git + GitHub (issues, PRs) | colaboração |
| Ferramentas | IntelliJ IDEA/VS Code, DB Browser for SQLite, MongoDB Compass, RedisInsight | desenvolvimento e inspeção |

## 2.4 Entregas por etapa

| Etapa | Escopo |
|---|---|
| **1 (parcial, 70–80%)** | Seções 1–6 da documentação; módulos `comum`, `persistencia-orm`, `desktop` e `api` com CRUD completo e testes; contrato de eventos, outbox e publicação; esqueleto do integrador (assinatura e log) |
| **2 (final)** | Integrador completo (transformação, aplicação, LWW, idempotência, retry/DLQ) com aplicadores do SQLite (`persistencia-orm`) e do MongoDB (`persistencia-odm`); desktop avisa integrador offline e alterações recebidas; testes de ponta a ponta (`testes-e2e`); demonstração offline → online |
