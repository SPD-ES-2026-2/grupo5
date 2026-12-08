# Seção 4 — Modelagem inicial

Fonte da verdade dos campos e regras: [specs/modelo-de-dominio.md](specs/modelo-de-dominio.md).
Fontes PlantUML equivalentes em [`docs/diagramas/`](diagramas/): `classes.puml`, `componentes.puml` e
`sequencia-*.puml` (um arquivo por diagrama de sequência).

## 4.1 Diagrama de classes (domínio)

O diagrama de classes do domínio, com as enumerações, está em
[04a-diagrama-de-classes.md](04a-diagrama-de-classes.md). Abaixo, como as relações do domínio são representadas
em cada banco.

### Modelo relacional (SQLite) x documental (MongoDB)

```mermaid
erDiagram
    obra ||--o| alvara : "1:1 (obra_id UNIQUE)"
    obra ||--o{ etapa : "1:N"
    etapa ||--o{ ocorrencia : "1:N"
    obra ||--o{ alocacao : ""
    funcionario ||--o{ alocacao : "N:M"
    etapa ||--o{ consumo : ""
    material ||--o{ consumo : "N:M"
```

| Relação | SQLite (ORMLite) | MongoDB (Spring Data) |
|---|---|---|
| Obra–Alvará 1:1 | tabela `alvara`, FK `obra_id` única | subdocumento `obras.alvara` (embutido) |
| Obra–Etapa 1:N | FK `etapa.obra_id` + `ForeignCollection` | coleção `etapas`, campo `obraId` |
| Etapa–Ocorrência 1:N | FK `ocorrencia.etapa_id` | coleção `ocorrencias`, campo `etapaId` |
| Funcionário–Obra N:M | tabela associativa `alocacao` | coleção `alocacoes` |
| Material–Etapa N:M | tabela associativa `consumo` | coleção `consumos` |

## 4.2 Arquitetura do sistema — diagrama de componentes

```mermaid
flowchart LR
    subgraph Canteiro["Máquina do canteiro (offline)"]
        direction TB
        UI["desktop<br/>JavaFX · MVC"]
        ORM["persistencia-orm<br/>ORMLite · Outbox"]
        SQLITE[("SQLite<br/>canteiro.sqlite")]
        INT["integrador<br/>Lettuce"]
        UI --> ORM --> SQLITE
        INT -->|"AplicadorSqlite<br/>(ServiceLoader)"| ORM
    end

    subgraph Comum["comum (biblioteca)"]
        DOM["regras · DTOs · EventoSincronizacao · GsonFactory<br/>SPI Aplicador"]
    end

    subgraph Barramento["Barramento de eventos"]
        REDIS[("Redis<br/>Pub/Sub crud-channel<br/>retry (zset) · dlq · idempotência")]
    end

    subgraph Escritorio["Escritório"]
        direction TB
        API["api<br/>Spring Boot REST"]
        MONGO[("MongoDB<br/>canteiro")]
        API --> MONGO
    end

    ODM["persistencia-odm<br/>driver MongoDB"]

    CLIENTE["Cliente HTTP<br/>(painel web, Postman)"] -->|REST/JSON| API

    UI -. PublicadorOutbox: PUBLISH .-> REDIS
    API -. PublicadorEventos: PUBLISH .-> REDIS
    REDIS -. SUBSCRIBE .-> INT
    INT -->|"AplicadorMongo<br/>(ServiceLoader)"| ODM --> MONGO

    UI -.usa.-> DOM
    ORM -.usa.-> DOM
    API -.usa.-> DOM
    INT -.usa.-> DOM
    ODM -.usa.-> DOM
```

| Componente | Interface fornecida | Interface requerida |
|---|---|---|
| `comum` | regras, DTOs, contrato de eventos | — |
| `persistencia-orm` | repositórios, outbox, `aplicarRemoto`, `AplicadorSqlite`, recebimentos | `comum`, JDBC SQLite |
| `persistencia-odm` | `AplicadorMongo`, conversor documento ↔ DTO | `comum`, MongoDB Java Driver |
| `desktop` | interface gráfica, barra de sincronização, aviso de alterações recebidas | `persistencia-orm`, Redis (publicação) |
| `api` | REST `/api/**` | `comum`, MongoDB, Redis (publicação) |
| `integrador` | — (processo) | Redis (assinatura, fila, idempotência), `Aplicador` de cada banco (pelo `ServiceLoader`, em tempo de execução) |

O módulo `testes-e2e` não é um componente do sistema: só contém os testes ponta a ponta, que montam desktop e
integrador no mesmo processo.

## 4.3 Diagramas de sequência — operações de integração

### 4.3.1 Canteiro registra uma ocorrência offline e sincroniza depois (BD1 → BD2)

```mermaid
sequenceDiagram
    autonumber
    actor Mestre as Mestre de obras
    participant C as OcorrenciaController (desktop)
    participant S as OcorrenciaService
    participant R as RepositorioOcorrencia (ORM)
    participant DB as SQLite
    participant P as PublicadorOutbox
    participant RD as Redis (crud-channel)
    participant I as Integrador
    participant M as MongoDB

    Mestre->>C: salvar ocorrência
    C->>S: registrar(dto)
    S->>S: RegrasOcorrencia.validar(dto)
    S->>R: inserir(entidade)
    R->>DB: transação: INSERT ocorrencia + INSERT outbox
    R-->>C: ocorrência salva
    loop a cada 10 s
        P->>DB: SELECT outbox WHERE publicado_em IS NULL
        alt Redis indisponível (offline)
            P->>DB: UPDATE outbox SET tentativas = tentativas + 1
        else Redis disponível
            P->>RD: PUBLISH crud-channel {CREATE, Ocorrencia, BD1}
            alt resposta 0 (nenhum assinante: integrador fora)
                P->>DB: UPDATE outbox SET tentativas = tentativas + 1
                Note over P: barra de status: "Integrador offline"
            else resposta ≥ 1
                P->>DB: UPDATE outbox SET publicado_em = agora
            end
        end
    end
    RD-->>I: mensagem (enfileirada na thread do integrador)
    I->>RD: SET canteiro:sync:evt:{eventId} 1 NX EX 7d
    alt evento já processado
        I-->>I: descarta (idempotência)
    else novo
        I->>M: AplicadorMongo: updateOne({_id, atualizadoEm < remoto}, $set/$unset)
        alt nenhum documento casou
            I->>M: insertOne(documento)
            opt chave duplicada (destino mais novo ou igual)
                I-->>I: descarta e loga (última escrita vence)
            end
        end
    end
    opt falha recuperável ao aplicar
        I->>RD: ZADD canteiro:sync:retry (próxima tentativa, falhas+1)
        Note over I,RD: esperas 1 s, 5 s, 30 s, 2 min, 10 min; depois LPUSH canteiro:sync:dlq
    end
```

### 4.3.2 Escritório altera o alvará pela API (BD2 → BD1, subdocumento → tabela própria)

```mermaid
sequenceDiagram
    autonumber
    actor Eng as Engenheiro
    participant A as AlvaraController (api)
    participant SV as ObraServico
    participant M as MongoDB
    participant PE as PublicadorEventos
    participant RD as Redis
    participant I as Integrador
    participant AS as AplicadorSqlite (ORM)
    participant DB as SQLite
    participant D as Desktop (MainController)

    Eng->>A: PUT /api/obras/{id}/alvara
    A->>SV: salvarAlvara(obraId, dto)
    SV->>SV: RegrasAlvara.validar(dto)
    SV->>M: $set obras.alvara (subdocumento, mesmo id)
    SV->>PE: publicar(UPDATE, Alvara, BD2)
    alt Redis disponível e integrador assinando
        PE->>RD: PUBLISH crud-channel (resposta ≥ 1)
    else falha ou nenhum assinante
        PE->>M: insert outbox (reenvio a cada 15 s)
    end
    A-->>Eng: 200 OK
    RD-->>I: mensagem
    I->>AS: aplicar(evento)
    AS->>AS: AlvaraDTO → entidade Alvara (tabela própria, FK obra_id)
    AS->>DB: transação: UPSERT alvara se remoto ≥ local (sem outbox) + INSERT recebimento_remoto
    loop a cada 3 s
        D->>DB: COUNT recebimento_remoto depois do último visto
        D-->>D: "1 alteração recebida do escritório · Atualizar tela"
    end
```

### 4.3.3 Conflito: as duas pontas editam a mesma etapa

```mermaid
sequenceDiagram
    autonumber
    participant D as Desktop (BD1)
    participant A as API (BD2)
    participant RD as Redis
    participant I as Integrador

    Note over D,A: Etapa X está em 40% nos dois bancos
    D->>D: 10:00 percentual = 60 (offline)
    A->>A: 10:05 percentual = 50
    A->>RD: UPDATE Etapa X (atualizadoEm 10:05, BD2)
    RD-->>I: aplica no SQLite → 50%
    Note over D: 10:30 conexão volta
    D->>RD: UPDATE Etapa X (atualizadoEm 10:00, BD1)
    RD-->>I: destino tem 10:05 > 10:00
    I-->>I: descarta (última escrita vence) e registra no log
    Note over D,A: Estado final consistente: 50% nos dois bancos
```
