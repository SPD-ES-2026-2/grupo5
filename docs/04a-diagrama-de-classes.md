# Seção 4.1 — Diagrama de classes (domínio)

Parte da [Seção 4 — Modelagem inicial](04-modelagem.md). Fonte da verdade dos campos e regras:
[specs/modelo-de-dominio.md](specs/modelo-de-dominio.md). Fonte PlantUML equivalente:
[`diagramas/classes.puml`](diagramas/classes.puml).

```mermaid
classDiagram
    direction LR

    class EntidadeBase {
        <<abstract>>
        +String id
        +Instant criadoEm
        +Instant atualizadoEm
        +boolean excluido
    }

    class Obra {
        +String nome
        +String endereco
        +String cidade
        +String uf
        +String responsavelTecnico
        +LocalDate dataInicio
        +LocalDate dataPrevistaFim
        +StatusObra status
    }
    class Alvara {
        +String numero
        +String orgaoEmissor
        +LocalDate dataEmissao
        +LocalDate dataValidade
        +situacao(LocalDate hoje) SituacaoAlvara
    }
    class Etapa {
        +String nome
        +int ordem
        +LocalDate dataInicioPrevista
        +LocalDate dataFimPrevista
        +int percentualConcluido
        +StatusEtapa status
    }
    class Ocorrencia {
        +Instant dataHora
        +TipoOcorrencia tipo
        +Gravidade gravidade
        +String descricao
        +int impactoDias
    }
    class Funcionario {
        +String nome
        +String cpf
        +Funcao funcao
        +String telefone
        +boolean ativo
    }
    class Alocacao {
        +Funcao funcaoNaObra
        +LocalDate dataInicio
        +LocalDate dataFim
    }
    class Material {
        +String nome
        +Unidade unidade
        +BigDecimal custoUnitario
    }
    class Consumo {
        +LocalDate data
        +BigDecimal quantidade
        +BigDecimal custoUnitarioNaData
        +custoTotal() BigDecimal
    }

    EntidadeBase <|-- Obra
    EntidadeBase <|-- Alvara
    EntidadeBase <|-- Etapa
    EntidadeBase <|-- Ocorrencia
    EntidadeBase <|-- Funcionario
    EntidadeBase <|-- Alocacao
    EntidadeBase <|-- Material
    EntidadeBase <|-- Consumo

    Obra "1" -- "0..1" Alvara : possui (1:1)
    Obra "1" *-- "0..*" Etapa : composta por (1:N)
    Etapa "1" *-- "0..*" Ocorrencia : registra (1:N)
    Obra "1" -- "0..*" Alocacao
    Funcionario "1" -- "0..*" Alocacao
    Etapa "1" -- "0..*" Consumo
    Material "1" -- "0..*" Consumo
```

**N:M:** `Funcionario ⟷ Obra` é realizada pela classe associativa **Alocacao** (com função e período);
`Material ⟷ Etapa` pela classe associativa **Consumo** (com quantidade e custo). Ambas são entidades de
primeira classe porque carregam atributos próprios.

## Enumerações

```mermaid
classDiagram
    class StatusObra {
        <<enumeration>>
        PLANEJADA
        EM_ANDAMENTO
        PARALISADA
        CONCLUIDA
    }
    class StatusEtapa {
        <<enumeration>>
        NAO_INICIADA
        EM_ANDAMENTO
        CONCLUIDA
    }
    class TipoOcorrencia {
        <<enumeration>>
        CHUVA
        ATRASO_MATERIAL
        FALTA_MAO_DE_OBRA
        ACIDENTE
        VISTORIA
        OUTRO
    }
    class Gravidade {
        <<enumeration>>
        BAIXA
        MEDIA
        ALTA
    }
    class Funcao {
        <<enumeration>>
        MESTRE_DE_OBRAS
        PEDREIRO
        SERVENTE
        ELETRICISTA
        ENCANADOR
        CARPINTEIRO
        ENGENHEIRO
        OUTRO
    }
    class Unidade {
        <<enumeration>>
        UN
        KG
        M
        M2
        M3
        SACO
        L
    }
    class SituacaoAlvara {
        <<enumeration>>
        VIGENTE
        A_VENCER
        VENCIDO
        SEM_ALVARA
    }
```
