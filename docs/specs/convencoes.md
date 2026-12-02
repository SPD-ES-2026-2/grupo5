# Spec — Convenções de código, documentação e testes

## Código

- Java 21. Identificadores de domínio em **português** (`Obra`, `percentualConcluido`); termos técnicos
  consagrados podem ficar em inglês (`Dao`, `Mapper`, `Controller`).
- Pacotes: `br.ufg.inf.canteiro.<modulo>.<camada>`.
- Sem Lombok. DTOs como `record`. Entidades com construtor vazio (exigência do ORMLite/Spring Data) + getters/setters.
- Nada de `System.out`: SLF4J (`private static final Logger LOG = LoggerFactory.getLogger(X.class);`).
- Sem `null` em retornos de busca: `Optional<T>`.
- Constantes de configuração com valores padrão sobrescrevíveis por propriedade de sistema/`application.yml`.

## JavaDoc (avaliado na seção 5)

Obrigatório em toda classe e método **público** de `comum`, `persistencia-orm`, services, controllers e integrador:

```java
/**
 * Registra o consumo de um material em uma etapa, copiando o custo unitário vigente.
 *
 * @param dto consumo a registrar; {@code id} pode ser nulo
 * @return o consumo persistido, com {@code id} e carimbos de tempo preenchidos
 * @throws ValidacaoException se quantidade ou data forem inválidas
 * @throws EntidadeNaoEncontradaException se o material ou a etapa não existirem
 */
```

Cada pacote tem `package-info.java` com um parágrafo explicando sua responsabilidade.
`mvn javadoc:aggregate` deve rodar sem *warnings* de documentação ausente nos módulos acima.

## Testes

- JUnit Jupiter (6.x, ver D13) + AssertJ (+ Mockito na API). Nome: `<Classe>Test`; métodos `deve<Comportamento>Quando<Condicao>()`
  com `@DisplayName` em português.
- Padrão Arrange/Act/Assert, um comportamento por teste.
- Testes que precisam de Docker: `@Tag("integracao")`, rodam só com `mvn -Pintegracao verify`.
- JaCoCo no parent POM; relatório agregado em `target/site/jacoco-aggregate`. Meta indicativa: ≥ 70% de linhas
  em `comum` e `persistencia-orm`, ≥ 60% em `api` (serviços).

## Git

- Conventional Commits em português, escopo = módulo:
  `feat(persistencia-orm): mapeamento 1:1 entre obra e alvará`, `test(api): cascata ao excluir obra`,
  `docs(modelagem): diagrama de sequência da sincronização`.
- Um commit nunca mistura dois módulos (isso facilita a revisão dos PRs).
- Commits pequenos e frequentes: o relatório individual referencia commits — um commit gigante é ruim para todos.

## Documentação

- Markdown em `docs/`; diagramas em **Mermaid** dentro do Markdown (renderiza no GitHub) e, em paralelo, fontes
  **PlantUML** em `docs/diagramas/*.puml` (formato usado pelo professor).
- Toda decisão não óbvia vira uma entrada em `docs/07-decisoes.md` (contexto → decisão → consequências).
