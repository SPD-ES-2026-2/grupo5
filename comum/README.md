# Módulo `comum` — núcleo compartilhado

Biblioteca Java pura (sem JavaFX, Spring ou ORMLite) usada pelo `desktop`, pela `api`, pelo `persistencia-orm`
e pelo `integrador`. Concentra tudo que precisa ser **igual** nos dois lados da sincronização:

| Pacote | Conteúdo |
|---|---|
| `dominio` | Enums (`StatusObra`, `StatusEtapa`, `TipoOcorrencia`, `Gravidade`, `Funcao`, `Unidade`, `SituacaoAlvara`, `Uf`), regras puras `Regras*`, `ValidadorCpf` e `CalculadoraResumoObra` |
| `dto` | Um `record` imutável por entidade (`ObraDTO`, `AlvaraDTO`, …) + `ResumoObraDTO`; todos implementam `RegistroSincronizavel` |
| `erro` | `ValidacaoException` (erros por campo), `RegraDeNegocioException`, `EntidadeNaoEncontradaException` e o `ColetorErros` |
| `evento` | Contrato de sincronização: `EventoSincronizacao`, `TipoOperacao`, `Origem`, `NomesEntidade`, `CanalRedis` |
| `json` | `GsonFactory`: `Instant` em ISO-8601, `LocalDate` em `yyyy-MM-dd`, `BigDecimal` como texto |
| `sincronizacao` | SPI dos aplicadores usados pelo integrador: `Aplicador`, `ProvedorAplicador`, `ResultadoAplicacao`, `FalhaAplicacaoException` |

Especificação: [`docs/specs/comum.md`](../docs/specs/comum.md) · regras: [`docs/specs/modelo-de-dominio.md`](../docs/specs/modelo-de-dominio.md).

## Como usar as regras

```java
RegrasObra.validar(obra);                                   // acumula todos os erros de campo
RegrasObra.validarMudancaDeStatus(atual, novo, etapas);     // transições + "todas as etapas concluídas"
StatusEtapa status = RegrasEtapa.statusPara(percentual);    // status sempre derivado
RegrasAlocacao.validarSobreposicao(nova, existentes);       // mesmo funcionário, mesma obra
BigDecimal total = RegrasConsumo.custoTotal(consumo);       // HALF_EVEN, 2 casas
ResumoObraDTO r = CalculadoraResumoObra.calcular(obra, alvara, etapas, ocorrencias, consumos, alocacoes, hoje);

EventoSincronizacao e = EventoSincronizacao.criar(TipoOperacao.UPDATE, Origem.BD1, etapaDTO, Instant.now());
String json = e.paraJson();                                 // publicado em CanalRedis.CRUD
EtapaDTO lida = EventoSincronizacao.deJson(json).dados(EtapaDTO.class);
```

Datas "hoje" e instantes "agora" sempre entram como parâmetro: as regras não leem o relógio, o que torna os
testes determinísticos.

## Compilar e testar

```bash
mvn -pl comum verify          # compila, roda os testes e gera o relatório do JaCoCo
mvn -pl comum install         # disponibiliza o módulo para os demais
```

Relatório de cobertura: `comum/target/site/jacoco/index.html`.

## Resultados dos testes

| Classe de teste | Casos | O que verifica |
|---|---|---|
| `ValidadorCpfTest` | 17 | CPFs válidos/inválidos, máscara, dígitos repetidos, nulo e vazio |
| `RegrasObraTest` | 20 | cada transição permitida/proibida; conclusão com etapa pendente; validação de campos |
| `RegrasEtapaTest` | 12 | status derivado (0, 1, 50, 99, 100); datas fora do período da obra; ordem única |
| `RegrasAlocacaoTest` | 8 | sobreposição aberta × aberta, fechada × aberta, adjacentes, obras diferentes; vínculos; vigência |
| `RegrasAlvaraTest` | 8 | vigente / a vencer (limite de 30 dias inclusive) / vencido / sem alvará |
| `RegrasConsumoTest` | 7 | arredondamento HALF_EVEN do custo total; quantidade, escala e data |
| `RegrasOcorrenciaFuncionarioMaterialTest` | 7 | acidente × gravidade; tolerância de 5 min; CPF e telefone; unicidade de material |
| `CalculadoraResumoObraTest` | 3 | obra sem etapas, com etapas, ignorando excluídos |
| `GsonFactoryTest` | 11 | ida e volta de cada DTO; formatos de data e decimal; nulos explícitos |
| `EventoSincronizacaoTest` | 17 | ida e volta do evento para as 8 entidades; formato do tutorial; JSON inválido |
| `FalhaAplicacaoExceptionTest` | 2 | falha recuperável × definitiva, mensagem e causa |
| `AplicadorTest` | 1 | `close()` padrão do aplicador não faz nada |
| **Total** | **113** | cobertura de linhas: **91,7%** (meta ≥ 70%) |
