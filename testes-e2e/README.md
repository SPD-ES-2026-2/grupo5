# testes-e2e — sincronização ponta a ponta

Módulo só de testes. Sobe **Redis** e **MongoDB** em contêineres (Testcontainers) e monta, no mesmo processo,
o lado do canteiro (SQLite, services do desktop, outbox e `PublicadorOutbox`) e o integrador (`RedisListenerServer`,
`Integrador`, aplicadores descobertos pelo `ServiceLoader`), para verificar o caminho completo:

```
desktop (SQLite + outbox) → PublicadorOutbox → Redis crud-channel → integrador → MongoDB
escritório (evento BD2)   → Redis crud-channel → integrador → SQLite (+ aviso "alterações recebidas")
```

## Cenários

| Teste | O que verifica |
|---|---|
| obra criada no desktop chega ao MongoDB | caminho BD1 → BD2 completo; documento igual ao registro do SQLite |
| integrador fora do ar | `PUBLISH` sem assinantes não perde o evento: ele fica no outbox, a barra mostra "Integrador offline" e a entrega acontece quando o integrador volta |
| alteração do escritório | caminho BD2 → BD1; o aviso de recebimento conta a alteração; aplicar não gera eco no outbox |
| conflito | canteiro (13h, offline) e escritório (14h) editam a mesma obra; os dois bancos terminam com a versão das 14h (*last-write-wins*) |
| mensagem duplicada | o mesmo `eventId` publicado duas vezes é aplicado uma vez |
| fora de ordem | etapa que chega antes da obra falha, vai para a fila de reprocessamento e é aplicada na nova tentativa |

## Como rodar

Os testes têm a tag `integracao`, então só rodam no perfil `integracao` (precisa de Docker):

```bash
mvn -Pintegracao verify -pl testes-e2e -am
```

No `mvn clean verify` comum o módulo compila, mas nenhum teste roda.
