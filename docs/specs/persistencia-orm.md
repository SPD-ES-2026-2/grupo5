# Spec — Módulo `persistencia-orm` (ORMLite + SQLite)

Pacote base: `br.ufg.inf.canteiro.orm`. Depende de `comum`, `ormlite-jdbc`, `sqlite-jdbc`, `slf4j`.
Usado pelo `desktop` e pelo `integrador`.

## Pacotes

```
persistencia-orm/
├── modelo/       entidades anotadas com ORMLite (EntidadeBase + 8 entidades + RegistroOutbox)
├── persister/    persisters customizados (Instant, LocalDate)
├── repositorio/  RepositorioBase<E, D> + um repositório por entidade + fachada Repositorios
├── mapper/       Entidade ↔ DTO (um mapper por entidade)
├── outbox/       RepositorioOutbox, GravadorOutbox
├── sincronizacao/ AplicadorSqlite, ProvedorAplicadorSqlite, RepositorioRecebimentos (etapa 2)
└── Banco         (fábrica do ConnectionSource, criação de tabelas, transações)
```

## Banco

- URL padrão: `jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite` (criar a pasta se não existir).
  Configurável por propriedade de sistema `canteiro.db.url` (os testes usam um arquivo em `@TempDir`).
- Ao abrir: `PRAGMA foreign_keys = ON`, `PRAGMA journal_mode = WAL` e `PRAGMA busy_timeout = 5000`
  (o integrador abre o mesmo arquivo que o desktop), `TableUtils.createTableIfNotExists` para todas as classes
  e criação dos índices únicos parciais (ver "Unicidade").
- Transações: `TransactionManager.callInTransaction(connectionSource, ...)`, exposto como
  `Banco.emTransacao(Callable)` (uma transação já aberta na thread é reaproveitada, sem aninhar).
  **Toda escrita de entidade + gravação no outbox acontece na mesma transação.**
- Conexões: `JdbcPooledConnectionSource` (o desktop usa várias threads). Os PRAGMAs são passados ao `sqlite-jdbc`
  (`SQLiteConfig`) na criação de **cada** conexão do pool, e as transações abrem com `BEGIN IMMEDIATE`, para que a
  espera por outra conexão/processo gravando respeite o `busy_timeout`.
- Construtores: `Banco()` (URL configurada), `Banco(String url)` e `Banco(String url, Clock relogio)` — o relógio
  fornece os carimbos de tempo e o "hoje" das regras (os testes usam um relógio fixo).

## Mapeamento das entidades

`EntidadeBase` (classe abstrata, não é tabela):

```java
@DatabaseField(id = true, columnName = "id")            String id;
@DatabaseField(columnName = "criado_em", canBeNull = false)    Instant criadoEm;
@DatabaseField(columnName = "atualizado_em", canBeNull = false) Instant atualizadoEm;
@DatabaseField(columnName = "excluido", canBeNull = false, defaultValue = "false") boolean excluido;
```

> **Datas**: o ORMLite 6.1 **não** persiste `Instant`/`LocalDate` nativamente (só `java.util.Date` e afins).
> Por isso `InstantPersister` e `LocalDatePersister` (subclasses de `StringType`) gravam ISO-8601 como texto,
> via `persisterClass = ...`. `Instant` usa largura fixa de 9 casas de fração (`2026-12-02T13:48:00.000000000Z`):
> com `Instant.toString()` a fração varia de tamanho e a ordem do texto deixaria de ser a cronológica.
> Texto ISO ordena corretamente e é legível no DB Browser for SQLite.
> `BigDecimal`: `dataType = DataType.BIG_DECIMAL` (texto, ex.: `"35.90"`). **Não** usar `BIG_DECIMAL_NUMERIC`:
> a coluna fica com afinidade `NUMERIC` e o SQLite converte o valor para `REAL`, perdendo a escala
> (`2.500` volta como `2.5`). Nenhuma soma é feita em SQL; os cálculos ficam em Java (`comum`).
> `boolean`: o ORMLite grava como inteiro `0`/`1` no SQLite — por isso os índices parciais usam `WHERE excluido = 0`.
> Chaves estrangeiras: `columnDefinition = "VARCHAR REFERENCES <tabela>(id)"`, verificadas pelo `foreign_keys = ON`.

| Classe | Tabela | Destaques do mapeamento |
|---|---|---|
| `Obra` | `obra` | `@ForeignCollectionField(eager = false) ForeignCollection<Etapa> etapas` (1:N); idem `alocacoes` |
| `Alvara` | `alvara` | `@DatabaseField(foreign = true, columnName = "obra_id", canBeNull = false, index = true) Obra obra` (**1:1**, garantido pelo índice único parcial `ux_alvara_obra`) |
| `Etapa` | `etapa` | `foreign = true` para `obra` (`obra_id`, index); `ForeignCollection` de `ocorrencias` e `consumos` |
| `Ocorrencia` | `ocorrencia` | `foreign = true` para `etapa` |
| `Funcionario` | `funcionario` | `cpf` com índice único parcial `ux_funcionario_cpf`; `ForeignCollection<Alocacao>` |
| `Alocacao` | `alocacao` | **associativa N:M**: `foreign` para `funcionario` e para `obra` + atributos próprios |
| `Material` | `material` | `ForeignCollection<Consumo>` |
| `Consumo` | `consumo` | **associativa N:M**: `foreign` para `material` e `etapa` + `quantidade`, `custo_unitario_na_data` |
| `RegistroOutbox` | `outbox` | ver abaixo |
| `RecebimentoRemoto` | `recebimento_remoto` | `entidade`, `registro_id`, `excluido`, `recebido_em` (índice); não sincronizável — só alimenta o aviso do desktop |

Enums: `dataType = DataType.ENUM_STRING`. Nomes de coluna em `snake_case`.
ORMLite não tem `@ManyToMany`: as tabelas associativas são classes explícitas, o que é desejável aqui
porque elas carregam atributos (função, período, quantidade, custo).

## Unicidade (índices únicos parciais)

Como a exclusão é lógica, **não** se usa `unique = true` do ORMLite (ele contaria também os excluídos).
O `Banco` cria, depois das tabelas, índices únicos parciais (única DDL escrita à mão, junto com os PRAGMAs):

```sql
CREATE UNIQUE INDEX IF NOT EXISTS ux_alvara_obra      ON alvara(obra_id)        WHERE excluido = 0;
CREATE UNIQUE INDEX IF NOT EXISTS ux_alvara_numero    ON alvara(numero)         WHERE excluido = 0;
CREATE UNIQUE INDEX IF NOT EXISTS ux_funcionario_cpf  ON funcionario(cpf)       WHERE excluido = 0;
CREATE UNIQUE INDEX IF NOT EXISTS ux_etapa_obra_ordem ON etapa(obra_id, ordem)  WHERE excluido = 0;
```

A unicidade de material (nome normalizado + unidade) é verificada só no repositório, porque a normalização
é feita em Java. Os repositórios verificam todas essas regras antes de gravar e lançam `RegraDeNegocioException`;
o índice é a garantia final.

## Repositórios

`RepositorioBase<E extends EntidadeBase, D extends RegistroSincronizavel>` encapsula um `Dao<E, String>`.
Leituras devolvem **DTOs** (o que o desktop e as regras de `comum` usam); escritas aceitam o DTO **ou** a entidade.
Os repositórios são obtidos pela fachada `Repositorios` (`new Repositorios(banco).obras()`, `.etapas()`...).

| Método | Comportamento |
|---|---|
| `Optional<D> buscarPorId(String id)` | ignora excluídos |
| `Optional<E> buscarEntidadePorId(String id)` | idem, devolvendo a entidade (para navegar pelas `ForeignCollection`) |
| `List<D> listar()` / `long contar()` | `excluido = false`, ordenação padrão por entidade |
| `D inserir(D)` / `E inserir(E)` | gera `id` se nulo, seta `criadoEm`/`atualizadoEm`, valida via `comum`, grava outbox (CREATE) |
| `D atualizar(D)` / `E atualizar(E)` | mantém `criadoEm`, avança `atualizadoEm`, valida, grava outbox (UPDATE) |
| `void excluir(String id)` | soft delete + cascata lógica (modelo §4), um evento DELETE por registro |
| `boolean aplicarRemoto(D)` / `boolean aplicarRemoto(E)` | **usado só pelo integrador**: upsert sem validar e sem gerar outbox, respeitando "última escrita vence" (aplica se não existir ou se `atualizadoEm` remoto `>=` local — empate favorece BD2); devolve `false` e loga quando descarta |

O `atualizadoEm` remoto vem no próprio DTO, por isso `aplicarRemoto` não recebe um `Instant` à parte; o retorno
`boolean` permite ao integrador contar e logar descartes. Quando aplica, `aplicarRemoto` grava também, na mesma
transação, uma linha em `recebimento_remoto` (o desktop usa essa tabela para avisar "alterações recebidas do
escritório"). Carimbos de tempo são truncados em milissegundos (a
precisão do MongoDB) e `atualizadoEm` sempre cresce a cada escrita do mesmo registro.

Consultas específicas (exemplos obrigatórios):
`RepositorioEtapa.listarPorObra(obraId)` (ordem asc) · `RepositorioOcorrencia.listarPorEtapa(etapaId)` ·
`RepositorioAlocacao.listarPorObra / listarPorFuncionario / vigentesEm(LocalDate)` ·
`RepositorioConsumo.listarPorEtapa / listarPorObra(obraId)` (join etapa) ·
`RepositorioAlvara.buscarPorObra(obraId)` · `RepositorioFuncionario.buscarPorCpf(cpf)`.

Use `QueryBuilder` do ORMLite (sem SQL cru, exceto PRAGMAs e a DDL dos índices parciais).

## Mappers

`ObraMapper.paraDTO(Obra)` / `ObraMapper.paraEntidade(ObraDTO)` etc. Chaves estrangeiras viram `obraId`, `etapaId`...
no DTO; na volta, o mapper cria a entidade estrangeira só com o id (`foreign` sem auto-refresh).

## Outbox (padrão *Transactional Outbox*)

Tabela `outbox`:

| Coluna | Tipo | Descrição |
|---|---|---|
| `id` | TEXT PK | UUID do evento (= `eventId`) |
| `entidade` | TEXT | ex.: `Obra` |
| `operacao` | TEXT | `CREATE` / `UPDATE` / `DELETE` |
| `payload` | TEXT | JSON do `EventoSincronizacao` completo (via `GsonFactory`) |
| `criado_em` | TEXT | ISO-8601 |
| `publicado_em` | TEXT NULL | preenchido quando publicado no Redis |
| `tentativas` | INTEGER | contador de falhas de publicação |

`GravadorOutbox.registrar(operacao, dto)` (o nome da entidade sai do tipo do DTO, via `NomesEntidade`) é chamado
pelos repositórios **dentro da transação**. `RepositorioOutbox` oferece ao publicador `listarPendentes(limite)`
(ordem de `criado_em`), `marcarPublicado(id)`, `incrementarTentativas(id)` e `contarPendentes()`.
A publicação (ler pendentes → `PUBLISH` → marcar `publicado_em`) é feita por `PublicadorOutbox` no `desktop`
(etapa 1: implementação simples, executada por um `ScheduledExecutorService` a cada 10 s; se o Redis estiver
fora, apenas incrementa `tentativas` e tenta depois — é exatamente o cenário offline do canteiro).

## Aplicador do SQLite (etapa 2)

`AplicadorSqlite` implementa a interface `Aplicador` de `comum` (ver `sincronizacao.md` §4) sobre os repositórios
deste módulo e é registrado para o `ServiceLoader` em
`META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador` (`ProvedorAplicadorSqlite`, banco
`BD1`, URL em `canteiro.db.url` — o mesmo arquivo do desktop). O integrador o recebe como dependência `runtime`.

| Situação | Resultado |
|---|---|
| evento do escritório (`BD2`) mais novo ou empatado | `APLICADO` via `aplicarRemoto` (sem outbox, com recebimento) |
| evento mais antigo que o registro local | `DESCARTADO_LWW` |
| falha do banco (`PersistenciaException`: banco ocupado, FK de pai ainda inexistente, índice único) | falha **recuperável** — o integrador tenta de novo |
| evento de origem `BD1`, dados ilegíveis, sem `id` ou sem `atualizadoEm` | falha **definitiva** — mensagens mortas |

`RepositorioRecebimentos`: `registrar`, `contarDepoisDe(instante)`, `listarDepoisDe`, `ultimoInstante`,
`limparAntesDe` (o provedor apaga os recebimentos com mais de 7 dias ao criar o aplicador).

## Testes mínimos

Todos com SQLite em arquivo temporário (`@TempDir`), um banco novo por teste.

- `BancoTest` — cria todas as tabelas; `foreign_keys` ligado.
- Para **cada** repositório: inserir/buscar/listar/atualizar/excluir; excluído não aparece em `listar()`.
- `RepositorioAlvaraTest` — segundo alvará ativo para a mesma obra falha (1:1); depois de excluir o primeiro, um novo é aceito.
- `RepositorioEtapaTest` — `listarPorObra` ordenado; `ForeignCollection` de Obra carrega as etapas (1:N).
- `RepositorioAlocacaoTest` — N:M navegável dos dois lados; sobreposição rejeitada.
- `RepositorioConsumoTest` — `custoUnitarioNaData` é snapshot (mudar o material não altera o consumo).
- `ExclusaoCascataTest` — excluir obra marca alvará, etapas, ocorrências, consumos e alocações.
- `OutboxTest` — cada escrita gera exatamente um registro; rollback da transação não deixa outbox órfão.
- `AplicarRemotoTest` — evento mais antigo que o registro local é ignorado; mais novo sobrescreve; não gera outbox;
  recebimento registrado só quando aplica.
- `AplicadorSqliteTest` — aplicado/descartado, alvará na tabela própria, exclusão lógica, falha recuperável × definitiva.
- `RepositorioRecebimentosTest`, `ProvedorAplicadorSqliteTest` — contagem após um instante, limpeza; criação pelo `ServiceLoader`.
- `MapperTest`: ida e volta entidade → DTO → entidade preserva todos os campos.
