# Spec — Modelo de domínio (fonte da verdade)

Esta spec define entidades, campos, cardinalidades e regras. As representações em SQLite
(`persistencia-orm.md`), MongoDB (`api-rest.md`) e no evento de sincronização (`sincronizacao.md`)
**derivam daqui**. Em caso de conflito entre specs, esta vence.

## 1. Atributos comuns (toda entidade sincronizável)

| Campo | Tipo Java | Regra |
|---|---|---|
| `id` | `String` (UUID v4) | Gerado por quem cria o registro (`UUID.randomUUID().toString()`). Imutável. |
| `criadoEm` | `Instant` | UTC. Definido na criação. Imutável. |
| `atualizadoEm` | `Instant` | UTC. Atualizado em **toda** escrita, inclusive exclusão lógica. Base do "última escrita vence". |
| `excluido` | `boolean` | Exclusão lógica. `true` = removido. Registros excluídos não aparecem em listagens. |

Por que: os dois bancos criam registros de forma independente e offline. Autoincremento colidiria;
exclusão física impediria propagar o "delete" e resolver conflitos.

## 2. Entidades

### 2.1 Obra

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `nome` | String | sim | 3–120 caracteres, sem espaços nas pontas |
| `endereco` | String | sim | até 200 |
| `cidade` | String | sim | até 80 |
| `uf` | String | sim | exatamente 2 letras maiúsculas, UF válida |
| `responsavelTecnico` | String | não | até 120 (nome do engenheiro) |
| `dataInicio` | LocalDate | sim | — |
| `dataPrevistaFim` | LocalDate | sim | `>= dataInicio` |
| `status` | `StatusObra` | sim | `PLANEJADA`, `EM_ANDAMENTO`, `PARALISADA`, `CONCLUIDA` (padrão `PLANEJADA`) |

Transições de status permitidas: `PLANEJADA → EM_ANDAMENTO`, `EM_ANDAMENTO ⇄ PARALISADA`,
`EM_ANDAMENTO → CONCLUIDA`. Qualquer outra lança `RegraDeNegocioException`.
Uma obra só pode ir para `CONCLUIDA` se todas as etapas não excluídas estiverem `CONCLUIDA`.

### 2.2 Alvara — **1:1 com Obra**

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `obraId` | String | sim | FK para Obra; **única** (uma obra tem no máximo um alvará ativo) |
| `numero` | String | sim | até 40; único no sistema |
| `orgaoEmissor` | String | sim | até 120 (ex.: "Prefeitura de Goiânia — SEPLANH") |
| `dataEmissao` | LocalDate | sim | — |
| `dataValidade` | LocalDate | sim | `> dataEmissao` |

Regra derivada: `situacao(LocalDate hoje)`, avaliada nesta ordem (enum `SituacaoAlvara`, calculado, não persistido):

1. `hoje > dataValidade` → `VENCIDO`;
2. `dataValidade − hoje <= 30 dias` (inclusive: faltando exatamente 30 dias ou vencendo hoje) → `A_VENCER`;
3. caso contrário → `VIGENTE`.

"Substituir" o alvará de uma obra que já tem um alvará ativo **atualiza o registro existente** (mesmo `id`);
um novo `id` só é gerado quando a obra não tem alvará ativo (nunca teve ou o anterior foi excluído).

### 2.3 Etapa — **N:1 com Obra** (Obra 1:N Etapa)

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `obraId` | String | sim | FK para Obra |
| `nome` | String | sim | 3–100 (ex.: "Fundação", "Alvenaria") |
| `ordem` | int | sim | `>= 1`; única entre as etapas não excluídas da mesma obra |
| `dataInicioPrevista` | LocalDate | sim | dentro do intervalo da obra |
| `dataFimPrevista` | LocalDate | sim | `>= dataInicioPrevista` e `<= obra.dataPrevistaFim` |
| `percentualConcluido` | int | sim | 0–100, padrão 0 |
| `status` | `StatusEtapa` | sim | **derivado** de `percentualConcluido`: 0 → `NAO_INICIADA`; 1–99 → `EM_ANDAMENTO`; 100 → `CONCLUIDA` |

O status é recalculado sempre que o percentual muda (nunca é setado diretamente).

### 2.4 Ocorrencia — **N:1 com Etapa** (Etapa 1:N Ocorrencia)

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `etapaId` | String | sim | FK para Etapa |
| `dataHora` | Instant | sim | não pode ser futura (tolerância de 5 min) |
| `tipo` | `TipoOcorrencia` | sim | `CHUVA`, `ATRASO_MATERIAL`, `FALTA_MAO_DE_OBRA`, `ACIDENTE`, `VISTORIA`, `OUTRO` |
| `gravidade` | `Gravidade` | sim | `BAIXA`, `MEDIA`, `ALTA` |
| `descricao` | String | sim | 5–1000 |
| `impactoDias` | int | sim | `>= 0`, padrão 0 |

Regra: `ACIDENTE` exige gravidade `MEDIA` ou `ALTA`.

### 2.5 Funcionario

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `nome` | String | sim | 3–120 |
| `cpf` | String | sim | 11 dígitos, armazenado sem máscara, dígitos verificadores válidos, único |
| `funcao` | `Funcao` | sim | `MESTRE_DE_OBRAS`, `PEDREIRO`, `SERVENTE`, `ELETRICISTA`, `ENCANADOR`, `CARPINTEIRO`, `ENGENHEIRO`, `OUTRO` |
| `telefone` | String | não | 10–11 dígitos, sem máscara |
| `ativo` | boolean | sim | padrão `true` |

### 2.6 Alocacao — **entidade associativa Funcionario N:M Obra**

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `funcionarioId` | String | sim | FK para Funcionario (deve estar `ativo`) |
| `obraId` | String | sim | FK para Obra (não pode estar `CONCLUIDA`) |
| `funcaoNaObra` | `Funcao` | sim | pode diferir da função cadastral |
| `dataInicio` | LocalDate | sim | — |
| `dataFim` | LocalDate | não | `null` = alocação em aberto; se presente, `>= dataInicio` |

Regra: um funcionário **não pode ter duas alocações com períodos sobrepostos na mesma obra**
(considerar `dataFim = null` como infinito). Alocação simultânea em obras diferentes é permitida.

### 2.7 Material

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `nome` | String | sim | 2–100 |
| `unidade` | `Unidade` | sim | `UN`, `KG`, `M`, `M2`, `M3`, `SACO`, `L` |
| `custoUnitario` | BigDecimal | sim | `>= 0`, escala 2 |

Regra: o par (`nome` normalizado em minúsculas, `unidade`) é único entre os não excluídos.

### 2.8 Consumo — **entidade associativa Material N:M Etapa**

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `materialId` | String | sim | FK para Material |
| `etapaId` | String | sim | FK para Etapa |
| `data` | LocalDate | sim | não futura |
| `quantidade` | BigDecimal | sim | `> 0`, escala 3 |
| `custoUnitarioNaData` | BigDecimal | sim | **cópia** do `custoUnitario` do material no momento do lançamento |

Derivado: `custoTotal = quantidade × custoUnitarioNaData`, arredondado HALF_EVEN, escala 2.
O snapshot de custo existe para que reajustar o preço do material não altere custos já lançados.
O snapshot é tirado na criação; numa atualização ele só é refeito se o `materialId` mudar.

## 2.9 Unicidade e exclusão lógica

Toda regra de unicidade acima ("único", "única") vale **somente entre registros não excluídos**. Um registro
excluído logicamente não impede criar outro com o mesmo valor (ex.: novo alvará para a obra cujo alvará foi
excluído, recadastro de um CPF de funcionário excluído). Cada lado garante isso no banco com índices únicos
**parciais** (`WHERE excluido = 0` no SQLite, `partialFilterExpression` no MongoDB) e, antes de gravar,
verifica no repositório/serviço para devolver uma `RegraDeNegocioException` com mensagem amigável.

Alterar as datas de uma obra valida apenas a própria obra; etapas já cadastradas não são revalidadas.

## 3. Cardinalidades (resumo)

| Relação | Tipo | Implementação relacional (SQLite) | Implementação documental (MongoDB) |
|---|---|---|---|
| Obra — Alvara | 1:1 | tabela `alvara` com `obra_id` UNIQUE | **subdocumento embutido** `obra.alvara` |
| Obra — Etapa | 1:N | FK `etapa.obra_id` | coleção `etapas` com `obraId` (referência) |
| Etapa — Ocorrencia | 1:N | FK `ocorrencia.etapa_id` | coleção `ocorrencias` com `etapaId` |
| Funcionario — Obra | N:M | tabela associativa `alocacao` | coleção `alocacoes` com `funcionarioId` e `obraId` |
| Material — Etapa | N:M | tabela associativa `consumo` | coleção `consumos` com `materialId` e `etapaId` |

A diferença no 1:1 (tabela separada x subdocumento) é **intencional**: demonstra a transformação
relacional ↔ documental que o integrador precisa fazer (ver `sincronizacao.md`).

## 4. Exclusão em cascata (lógica)

- Excluir Obra → exclui logicamente seu Alvara, suas Etapas (e, por consequência, Ocorrências e Consumos
  dessas etapas) e suas Alocações.
- Excluir Etapa → exclui Ocorrências e Consumos dela.
- Excluir Funcionario ou Material **com** alocações/consumos não excluídos → **proibido**
  (`RegraDeNegocioException`); sugerir inativar (Funcionario) em vez de excluir.
- Cada exclusão em cascata gera seu próprio evento DELETE (uma entidade por evento).

## 5. Consultas/relatórios de domínio

`ResumoObra` (calculado; não persistido), exposto no desktop (painel) e na API (`GET /api/obras/{id}/resumo`):

| Campo | Cálculo |
|---|---|
| `percentualGeral` | média simples de `percentualConcluido` das etapas não excluídas (0 se não houver) |
| `etapasPorStatus` | contagem por `StatusEtapa` |
| `diasDeImpacto` | soma de `impactoDias` das ocorrências |
| `dataPrevistaAjustada` | `dataPrevistaFim + diasDeImpacto` |
| `custoMateriais` | soma de `custoTotal` dos consumos de todas as etapas |
| `funcionariosAlocadosHoje` | alocações vigentes na data de hoje |
| `situacaoAlvara` | `SituacaoAlvara` ou `SEM_ALVARA` |

O cálculo é uma função pura em `comum` (`CalculadoraResumoObra`), que recebe listas de DTOs.
Assim os dois lados usam o mesmo código e ele é trivial de testar.

## 6. Erros de domínio

- `ValidacaoException` (campo inválido; carrega lista `campo → mensagem`).
- `RegraDeNegocioException` (regra violada, ex.: transição de status inválida, sobreposição de alocação).
- `EntidadeNaoEncontradaException`.

Todas em `comum`, todas *unchecked*, mensagens em português voltadas ao usuário final.
