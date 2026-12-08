# persistencia-orm — ORMLite + SQLite

Persistência local do canteiro. Mapeia as 8 entidades do domínio para tabelas SQLite com **ORMLite 6.1**,
oferece repositórios que validam as regras de `comum` antes de gravar, faz exclusão lógica com cascata e grava,
na mesma transação de cada escrita, o evento de sincronização no **outbox**. É usado pelo `desktop` (CRUD) e pelo
`integrador` (aplicação de eventos remotos com "última escrita vence").

Especificação: [`docs/specs/persistencia-orm.md`](../docs/specs/persistencia-orm.md).

## Estrutura

```
br.ufg.inf.canteiro.orm
├── Banco                   abre o SQLite (PRAGMAs, tabelas, índices parciais), DAOs e transações
├── PersistenciaException   falha técnica do banco (não verificada)
├── modelo/                 EntidadeBase + Obra, Alvara, Etapa, Ocorrencia, Funcionario, Alocacao,
│                           Material, Consumo + RegistroOutbox e RecebimentoRemoto (anotações ORMLite)
├── persister/              InstantPersister, LocalDatePersister (java.time ↔ texto ISO-8601)
├── mapper/                 XMapper.paraDTO(entidade) / XMapper.paraEntidade(dto), um por entidade
├── repositorio/            RepositorioBase<E, D>, 8 repositórios e a fachada Repositorios
├── outbox/                 GravadorOutbox (grava eventos), RepositorioOutbox (lê/marca para o publicador)
└── sincronizacao/          AplicadorSqlite e ProvedorAplicadorSqlite (usados pelo integrador via ServiceLoader),
                            RepositorioRecebimentos (aviso de alterações recebidas no desktop)
```

## Como usar

```java
try (Banco banco = new Banco()) {                 // ~/.canteiro/canteiro.sqlite ou -Dcanteiro.db.url=...
    Repositorios repos = new Repositorios(banco);

    ObraDTO obra = repos.obras().inserir(novaObra); // id, carimbos, validação, outbox (CREATE)
    repos.alvaras().salvarDaObra(alvara);           // cria ou substitui (mesmo id) o alvará da obra
    repos.etapas().inserir(etapa);                  // status derivado do percentual
    List<EtapaDTO> etapas = repos.etapas().listarPorObra(obra.id());
    repos.obras().excluir(obra.id());               // exclusão lógica em cascata, um DELETE por registro

    repos.emTransacao(() -> { /* várias escritas: tudo ou nada */ return null; });
}
```

- **Leituras devolvem DTOs** de `comum`; `buscarEntidadePorId` devolve a entidade ORMLite para navegar pelas
  `ForeignCollection`. **Escritas aceitam DTO ou entidade.**
- Erros: `ValidacaoException` (campos), `RegraDeNegocioException` (unicidade, transição de status, sobreposição,
  exclusão proibida), `EntidadeNaoEncontradaException` (registro ou pai inexistente/excluído) e
  `PersistenciaException` (falha técnica).
- O "hoje" e o "agora" das regras vêm do `Clock` do `Banco` (`new Banco(url, clock)` nos testes).

## Mapeamento das relações

| Relação | Tipo | Tabelas / colunas | ORMLite |
|---|---|---|---|
| Obra — Alvará | 1:1 | `alvara.obra_id` → `obra(id)`; índice único parcial `ux_alvara_obra` | `@DatabaseField(foreign = true)` em `Alvara` |
| Obra — Etapa | 1:N | `etapa.obra_id` → `obra(id)` | `foreign` em `Etapa`; `ForeignCollection<Etapa>` em `Obra` |
| Etapa — Ocorrência | 1:N | `ocorrencia.etapa_id` → `etapa(id)` | `foreign` em `Ocorrencia`; `ForeignCollection<Ocorrencia>` em `Etapa` |
| Funcionário — Obra | N:M | associativa `alocacao` (`funcionario_id`, `obra_id`, função, período) | classe `Alocacao`; coleções em `Funcionario` e `Obra` |
| Material — Etapa | N:M | associativa `consumo` (`material_id`, `etapa_id`, data, quantidade, custo) | classe `Consumo`; coleções em `Material` e `Etapa` |

As chaves estrangeiras são declaradas como `VARCHAR REFERENCES tabela(id)` e verificadas pelo SQLite
(`PRAGMA foreign_keys = ON`). As associativas são classes explícitas porque carregam atributos próprios.

### Tipos no SQLite (verificado nos testes)

| Java | Coluna | Como fica gravado |
|---|---|---|
| `boolean` | inteiro | `0` / `1` — os índices parciais usam `WHERE excluido = 0` |
| `Instant` | texto | `2026-12-02T13:48:00.000000000Z` (ISO-8601, 9 casas fixas: a ordem do texto é a cronológica) |
| `LocalDate` | texto | `2026-12-02` |
| `BigDecimal` | texto | `35.90` (`DataType.BIG_DECIMAL`; `BIG_DECIMAL_NUMERIC` viraria `REAL` e perderia a escala) |
| enums | texto | nome da constante (`ENUM_STRING`) |

O ORMLite 6.1 não tem tipos para `java.time`; os persisters do pacote `persister` fazem a conversão.

### Unicidade com exclusão lógica

Não se usa `unique = true` (contaria os excluídos). O `Banco` cria índices únicos **parciais**:
`ux_alvara_obra`, `ux_alvara_numero`, `ux_funcionario_cpf`, `ux_etapa_obra_ordem` (todos `WHERE excluido = 0`).
Os repositórios verificam antes de gravar para devolver uma mensagem amigável; o índice é a garantia final.
A unicidade de material (nome normalizado + unidade) é verificada só no repositório.

## Banco e concorrência

- URL padrão `jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite` (a pasta é criada); sobrescrita por
  `-Dcanteiro.db.url=...`.
- `JdbcPooledConnectionSource`: várias threads (interface + publicador) podem usar o banco. Cada conexão do pool
  é aberta com `foreign_keys = ON`, `journal_mode = WAL` e `busy_timeout = 5000`; as transações começam com
  `BEGIN IMMEDIATE`, então quem chega depois espera (até 5 s) em vez de falhar — vale também para o integrador,
  que abre o mesmo arquivo em outro processo.
- Não use `jdbc:sqlite::memory:` (cada conexão do pool veria um banco diferente).

## Outbox

Toda escrita feita pelos repositórios grava, **na mesma transação**, uma linha em `outbox`:

| Coluna | Conteúdo |
|---|---|
| `id` | `eventId` do evento |
| `entidade`, `operacao` | ex.: `Etapa`, `UPDATE` |
| `payload` | JSON completo do `EventoSincronizacao` (origem `BD1`), pronto para o `PUBLISH` |
| `criado_em` | instante da gravação (estritamente crescente no processo) |
| `publicado_em` | `NULL` enquanto pendente |
| `tentativas` | falhas de publicação |

Se a transação for desfeita, a linha do outbox também é. O `PublicadorOutbox` do desktop usa
`repos.outbox().listarPendentes(100)`, publica cada `getPayload()` e chama `marcarPublicado(id)` — ou
`incrementarTentativas(id)` se o Redis estiver fora. `contarPendentes()` alimenta a barra de status.

`aplicarRemoto` (integrador) grava sem validar e **sem** outbox, aplicando "última escrita vence": aplica se o
registro não existir ou se `atualizadoEm` remoto for maior ou igual ao local (empate: vence o escritório);
caso contrário devolve `false` e registra no log. Quando aplica, grava na mesma transação uma linha em
`recebimento_remoto`.

## Aplicador do SQLite (integrador)

`AplicadorSqlite` é a implementação da interface `Aplicador` de `comum` para o SQLite do canteiro. O integrador o
encontra pelo `ServiceLoader` (arquivo `META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador`)
e abre o banco em `canteiro.db.url` — o mesmo arquivo do desktop. Eventos do escritório (`BD2`) passam por
`aplicarRemoto`; falha do banco (FK de pai ainda inexistente, banco ocupado) é **recuperável** e o integrador tenta
de novo; evento de origem errada ou com dados ilegíveis é falha **definitiva**.

```java
try (AplicadorSqlite aplicador = new AplicadorSqlite(banco, false)) {
    ResultadoAplicacao r = aplicador.aplicar(evento);      // APLICADO ou DESCARTADO_LWW
}
long novos = repos.recebimentos().contarDepoisDe(ultimoVisto); // aviso do desktop
```

## Build e testes

```bash
mvn -pl persistencia-orm verify     # compila, roda os testes e gera o JaCoCo em target/site/jacoco
mvn -pl persistencia-orm install    # instala no repositório local para o desktop e o integrador
```

Os testes usam um arquivo SQLite novo em `@TempDir` por teste e um relógio fixo; não precisam de Docker.

## Resultados dos testes

| Classe de teste | Testes | O que cobre |
|---|---:|---|
| `BancoTest` | 16 | tabelas, PRAGMAs, índices parciais, `REFERENCES`, tipos gravados, escala do `BigDecimal`, transações, concorrência |
| `PersisterTest` | 4 | `Instant`/`LocalDate` ↔ texto, ordem do texto, texto inválido no banco |
| `MapperTest` | 9 | ida e volta entidade ↔ DTO das 8 entidades |
| `RepositorioObraTest` | 17 | CRUD, carimbos, status padrão, transições, conclusão com etapas pendentes |
| `RepositorioAlvaraTest` | 8 | CRUD, 1:1 (repositório e índice), número único, substituir mantendo o id |
| `RepositorioEtapaTest` | 8 | CRUD, `listarPorObra` ordenado, `ForeignCollection` (1:N), status derivado, ordem única |
| `RepositorioOcorrenciaTest` | 6 | CRUD, ordenação, junção por obra, `ForeignCollection`, data futura |
| `RepositorioFuncionarioTest` | 6 | CRUD, CPF único entre ativos, recadastro, exclusão proibida com alocação |
| `RepositorioAlocacaoTest` | 8 | CRUD, N:M navegável dos dois lados, sobreposição, vínculos, `vigentesEm` |
| `RepositorioMaterialTest` | 4 | CRUD, unicidade nome+unidade, exclusão proibida com consumo |
| `RepositorioConsumoTest` | 7 | CRUD, snapshot do custo, novo snapshot ao trocar material, junção por obra, N:M |
| `ExclusaoCascataTest` | 4 | cascata de obra e de etapa, um `DELETE` por registro |
| `OutboxTest` | 10 | um registro por escrita, payload, rollback sem órfão, pendentes, publicado, tentativas |
| `AplicarRemotoTest` | 10 | LWW (novo/antigo/empate), sem outbox, sem validação, exclusão remota, FK ausente, recebimento só quando aplica |
| `AplicadorSqliteTest` | 8 | aplicado/descartado, alvará na tabela própria, exclusão lógica, falha recuperável × definitiva, dono do banco |
| `RepositorioRecebimentosTest` | 4 | contar/listar só o que chegou depois de um instante, último instante nulo, limpeza, limite inválido |
| `ProvedorAplicadorSqliteTest` | 2 | criação pelo `ServiceLoader` com `canteiro.db.url`; limpeza dos recebimentos antigos |
| **Total** | **131** | 0 falhas |

Cobertura (JaCoCo, `mvn -pl persistencia-orm verify`): **93,6 % das linhas** e 79,0 % dos ramos do módulo
(repositórios 99,2 %, persisters e mappers 100 %, sincronização 86,5 %, outbox 84,6 %, modelo 95,5 %, `Banco` 71,8 %).
