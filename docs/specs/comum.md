# Spec — Módulo `comum` (núcleo compartilhado)

Pacote base: `br.ufg.inf.canteiro.comum`. **Sem dependência de framework** (nada de JavaFX, Spring, ORMLite).
Dependências permitidas: Gson, SLF4J API.

## Pacotes

```
comum/
├── dominio/        enums + regras puras
│   ├── StatusObra, StatusEtapa, TipoOcorrencia, Gravidade, Funcao, Unidade, SituacaoAlvara, Uf
│   ├── RegrasObra            (validar, transicaoPermitida(de, para), podeConcluir(etapas))
│   ├── RegrasAlvara          (validar, situacao(alvara, hoje))
│   ├── RegrasEtapa           (validar(etapa, obra), statusPara(percentual), ordemDisponivel(...))
│   ├── RegrasOcorrencia      (validar, regra ACIDENTE)
│   ├── RegrasFuncionario     (validar) + ValidadorCpf
│   ├── RegrasAlocacao        (validar, haSobreposicao(nova, existentes))
│   ├── RegrasMaterial        (validar, chaveUnicidade(nome, unidade))
│   ├── RegrasConsumo         (validar, custoTotal(quantidade, custoUnitario))
│   └── CalculadoraResumoObra (função pura → ResumoObraDTO)
├── dto/            records imutáveis, um por entidade + ResumoObraDTO
├── erro/           ValidacaoException, RegraDeNegocioException, EntidadeNaoEncontradaException
├── evento/         EventoSincronizacao, TipoOperacao, Origem, NomesEntidade, CanalRedis
├── json/           GsonFactory (adapters para Instant, LocalDate, BigDecimal como string)
└── sincronizacao/  SPI dos aplicadores (etapa 2): Aplicador, ProvedorAplicador, ResultadoAplicacao,
                    FalhaAplicacaoException (recuperável × definitiva)
```

## DTOs (records)

Um record por entidade com **exatamente** os campos de `modelo-de-dominio.md` + os comuns:

```java
public record ObraDTO(String id, Instant criadoEm, Instant atualizadoEm, boolean excluido,
                      String nome, String endereco, String cidade, String uf, String responsavelTecnico,
                      LocalDate dataInicio, LocalDate dataPrevistaFim, StatusObra status) { }
```

Idem `AlvaraDTO`, `EtapaDTO`, `OcorrenciaDTO`, `FuncionarioDTO`, `AlocacaoDTO`, `MaterialDTO`, `ConsumoDTO`.
Os DTOs são a **linguagem comum** entre os módulos: ORM e Mongo mapeiam de/para eles, e eles viajam no evento.

## Regras

- Métodos estáticos ou classes sem estado; recebem DTOs e devolvem resultado ou lançam exceção de `erro/`.
- `validar(...)` acumula **todos** os erros de campo antes de lançar `ValidacaoException` (não para no primeiro).
- Datas "hoje" e "agora" entram como parâmetro (`Clock` ou `LocalDate hoje`) para os testes serem determinísticos.

## JSON (`GsonFactory`)

- `GsonFactory.criar()` devolve um `Gson` configurado:
  `Instant` ↔ ISO-8601 (`2026-12-02T13:48:00Z`), `LocalDate` ↔ `yyyy-MM-dd`, `BigDecimal` ↔ string (`"12.50"`).
- Usado para o campo `data` do evento e para o payload do outbox.

## Evento

Ver `sincronizacao.md` §2. A classe `EventoSincronizacao` mora aqui para ser usada por desktop, API e integrador.

## SPI dos aplicadores (`sincronizacao/`)

Contrato entre o integrador e os módulos de persistência (ver `sincronizacao.md` §4): o integrador só conhece
estas interfaces; `persistencia-orm` e `persistencia-odm` registram um `ProvedorAplicador` em
`META-INF/services/br.ufg.inf.canteiro.comum.sincronizacao.ProvedorAplicador`, carregado com `ServiceLoader`.
`FalhaAplicacaoException.recuperavel(...)` pede nova tentativa (banco fora, pai ainda inexistente);
`FalhaAplicacaoException.definitiva(...)` manda o evento direto para as mensagens mortas.

## Testes mínimos (`comum/src/test`)

- `ValidadorCpfTest` — válidos, inválidos, todos os dígitos iguais, com máscara, nulo.
- `RegrasObraTest` — cada transição permitida/proibida; concluir com etapa pendente.
- `RegrasEtapaTest` — status derivado (0, 1, 99, 100), datas fora do intervalo da obra.
- `RegrasAlocacaoTest` — sobreposição: aberta x aberta, fechada x aberta, adjacentes (não sobrepõe), obras diferentes.
- `RegrasAlvaraTest` — VIGENTE / A_VENCER (limite de 30 dias) / VENCIDO.
- `RegrasConsumoTest` — arredondamento HALF_EVEN do custo total.
- `CalculadoraResumoObraTest` — obra sem etapas, com etapas, com excluídos ignorados.
- `GsonFactoryTest` — ida e volta de cada DTO e do `EventoSincronizacao` (round-trip igual).
- `FalhaAplicacaoExceptionTest`, `AplicadorTest` — falha recuperável × definitiva; `close()` padrão do aplicador.
