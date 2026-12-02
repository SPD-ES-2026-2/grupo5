# Seção 1 — Introdução

## 1.1 Contexto

Na construção civil, o **diário de obra** (ou Relatório Diário de Obra — RDO) registra o que aconteceu
em cada dia no canteiro: etapas executadas, equipe presente, materiais consumidos, chuva, atrasos,
acidentes e vistorias. Ele é base para medir o avanço físico, justificar atrasos contratualmente e
controlar custos.

## 1.2 Descrição do problema

O registro acontece **no canteiro**, onde a conectividade costuma ser ruim ou inexistente: obras em
loteamentos novos, subsolos, áreas rurais. A gestão, por outro lado, acontece **no escritório**, onde o
engenheiro responsável acompanha várias obras ao mesmo tempo e precisa replanejar etapas, alocar equipes
e consultar custos.

Os problemas comuns hoje:

1. **Registro em papel ou planilha** — transcrito depois, com atraso e erros; difícil de consultar.
2. **Sistemas 100% online** — inutilizáveis sem internet; o mestre de obras desiste e volta ao papel.
3. **Duas bases desconectadas** — o canteiro e o escritório editam cópias diferentes que divergem.

## 1.3 Proposta

O **Canteiro** separa as duas realidades e as integra:

- Uma **aplicação desktop** (JavaFX) instalada no notebook do canteiro, com banco **local SQLite**,
  que funciona inteiramente offline.
- Uma **API REST** (Spring Boot) no escritório, com banco **MongoDB**, consumível por painéis web/mobile.
- Um **integrador** que, por meio de **Redis Pub/Sub**, propaga cada operação de CRUD de um lado para o
  outro, nos dois sentidos, com tolerância a falhas e resolução de conflitos.

## 1.4 Justificativa e motivação

- **Aderência à arquitetura da disciplina com motivo real**: o SQLite existe porque o canteiro é offline;
  o MongoDB porque é o servidor central; o Redis porque os dois lados editam os mesmos dados.
- **Profundidade técnica**: exercita ORM (mapeamento relacional, chaves estrangeiras, tabelas associativas),
  ODM (documentos, subdocumentos embutidos x referências) e a transformação entre os dois modelos.
- **Problemas clássicos de sistemas distribuídos em escala pequena**: identidade global (UUID),
  exclusão lógica, padrão *Outbox*, idempotência e conflito "última escrita vence".
- **Domínio concreto e compreensível**, com as três cardinalidades (1:1, 1:N, N:M) aparecendo de forma natural.

## 1.5 Escopo

**Dentro do escopo:** obras, alvarás, etapas, ocorrências, funcionários e sua alocação em obras,
materiais e seu consumo por etapa; resumo de avanço e custo por obra; sincronização bidirecional.

**Fora do escopo:** autenticação/perfis de usuário, anexos de fotos, orçamento e cronograma financeiro
completos, aplicativo mobile.
