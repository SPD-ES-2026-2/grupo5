# persistencia-odm — MongoDB Java Driver

Mapeamento objeto-documento usado pelo **integrador** para gravar no MongoDB do escritório o que veio do canteiro.
Escreve no **mesmo formato de documento que o Spring Data MongoDB da API**, então a API lê sem adaptação o que o
integrador gravou. Especificação: [`docs/specs/persistencia-odm.md`](../docs/specs/persistencia-odm.md).

## Estrutura

```
br.ufg.inf.canteiro.odm
├── Colecoes                nome da coleção de cada entidade
├── ConversorDocumentos     DTO ↔ Document (_id, Date, Decimal128, enum pelo nome, nulos omitidos, alvará embutido)
├── AplicadorMongo          Aplicador do BD2: upsert com "última escrita vence" atômico
└── ProvedorAplicadorMongo  encontrado pelo ServiceLoader (META-INF/services)
```

## Como usar

O integrador não chama este módulo diretamente: basta ele estar no classpath (dependência `runtime`), e o
`ServiceLoader` encontra o `ProvedorAplicadorMongo`. Uso direto, por exemplo em testes:

```java
Properties config = new Properties();
config.setProperty("canteiro.mongo.uri", "mongodb://localhost:27017/canteiro");
try (Aplicador mongo = new ProvedorAplicadorMongo().criar(config)) {
    ResultadoAplicacao r = mongo.aplicar(evento);   // evento de origem BD1
}

Document doc = ConversorDocumentos.paraDocumento(obraDTO);
ObraDTO volta = ConversorDocumentos.paraDTO(doc, ObraDTO.class);
```

Atualizações usam `$set`/`$unset` campo a campo com o filtro `atualizadoEm < remoto`, então nunca sobrescrevem uma
versão mais nova, preservam o alvará embutido na obra e não apagam campos gravados pela API.

## Build e testes

```bash
mvn -pl persistencia-odm verify                 # testes sem Docker
mvn -Pintegracao -pl persistencia-odm verify    # inclui o aplicador contra MongoDB real (Testcontainers)
```

## Resultados dos testes

| Classe de teste | Testes | O que cobre | Docker? |
|---|---:|---|---|
| `ConversorDocumentosTest` | 6 | ida e volta das 8 entidades; `_id`, datas, enum e nulos como o Spring Data; `Decimal128`; alvará embutido com `id` e sem `obraId`; campos ausentes; coleções | não |
| `ProvedorAplicadorMongoTest` | 3 | `ServiceLoader`; URI da propriedade, da variável ou padrão; recusa evento do BD2 | não |
| `AplicadorMongoIntegracaoTest` | 9 | 8 entidades no formato da API; LWW (mais novo, mais antigo, empate); alvará preservado; `$unset` de nulos; exclusão lógica; alvará sem obra e índice único = falha recuperável | sim (`@Tag("integracao")`) |
| **Total** | **18** | 0 falhas | |

Cobertura (JaCoCo, `mvn -pl persistencia-odm verify`, sem Docker): **62,7 % das linhas**. O `AplicadorMongo` só é
exercitado pelo teste de integração (`-Pintegracao`), que não entra nesse número.
