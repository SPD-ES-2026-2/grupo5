# Seção 8 — Roteiro de demonstração da sincronização

Roteiro para mostrar, ao vivo, o canteiro offline e o escritório trabalhando sobre os mesmos dados. Os mesmos
cenários são verificados automaticamente pelo módulo `testes-e2e` (`mvn -Pintegracao verify -pl testes-e2e -am`).

## 8.1 Preparação (uma vez)

```bash
docker compose up -d          # MongoDB em 27017, Redis em 6379
mvn clean install             # compila e instala os módulos
```

Abra **quatro terminais**, todos na raiz do projeto. O desktop e o integrador precisam usar **o mesmo arquivo
SQLite**; o padrão dos dois é `~/.canteiro/canteiro.sqlite`.

| Terminal | Comando | O que mostrar |
|---|---|---|
| 1 — API (escritório) | `mvn -pl api spring-boot:run` | requisições REST |
| 2 — Integrador | `mvn -pl integrador exec:java` | uma linha de log por evento: `[BD1 → BD2] …` / `[BD2 → BD1] …` |
| 3 — Desktop (canteiro) | `mvn -pl desktop javafx:run` | barra de status e aviso de alterações recebidas |
| 4 — Consultas | `curl`, `docker exec … mongosh`, `docker exec … redis-cli` | o estado de cada banco |

Para consultar o MongoDB e o Redis no terminal 4:

```bash
docker exec -it canteiro-mongo mongosh canteiro --quiet --eval 'db.obras.find({}, {nome: 1, atualizadoEm: 1})'
docker exec -it canteiro-redis redis-cli PUBSUB NUMSUB crud-channel     # 1 = integrador assinando
```

## 8.2 Cena 1 — Canteiro → escritório (BD1 → BD2)

1. No desktop, **Obras → Nova obra**: "Residencial Flamboyant", Goiânia/GO, datas e status Planejada. Salve.
2. A barra de status mostra "Redis online · Integrador online", e "1 evento pendente" some na rodada seguinte
   (até 10 s).
3. Terminal 2: `[BD1 → BD2] CREATE Obra id=… — aplicado`.
4. Terminal 4: `curl -s localhost:8080/api/obras | jq` — a obra criada no desktop aparece na API.
5. Repita com o alvará e duas etapas: o alvará vira o subdocumento `alvara` da obra no MongoDB.

## 8.3 Cena 2 — Escritório → canteiro (BD2 → BD1)

1. Terminal 4: atualize uma etapa pela API (ids da cena 1):

   ```bash
   curl -s -X PUT localhost:8080/api/etapas/<etapaId> -H 'Content-Type: application/json' -d '{
     "nome": "Fundação e baldrame", "ordem": 1, "dataInicioPrevista": "2026-03-02",
     "dataFimPrevista": "2026-05-29", "percentualConcluido": 65 }'
   ```

2. Terminal 2: `[BD2 → BD1] UPDATE Etapa id=… — aplicado`.
3. Desktop: em até 3 s aparece o aviso azul **"1 alteração recebida do escritório"**. Clique em
   **Atualizar tela**: a etapa passa a 65 % e "Em andamento". A alteração não gerou evento de volta (sem eco):
   a barra continua com "Nenhum evento pendente".

## 8.4 Cena 3 — Integrador fora do ar

1. Pare o integrador (Ctrl+C no terminal 2).
2. No desktop, registre uma ocorrência na etapa. A barra mostra **"Integrador offline · 1 evento pendente"**:
   o Redis está no ar, mas ninguém assina o canal, e o evento continua no outbox em vez de se perder.
3. Pela API, altere a obra (`PUT /api/obras/{id}`): a API também guarda o evento no seu outbox
   (log `Evento … guardado no outbox: Nenhum assinante no canal crud-channel (integrador fora do ar?)`).
4. Suba o integrador de novo. Em até 15 s os dois outboxes são reenviados, o terminal 2 mostra os dois eventos e a
   barra volta a "Integrador online · Nenhum evento pendente".

## 8.5 Cena 4 — Canteiro sem rede (Redis fora)

1. `docker compose stop redis`.
2. Edite e crie registros no desktop: tudo funciona; a barra mostra **"Redis offline · N eventos pendentes"**.
3. `docker compose start redis`: em até 10 s o desktop publica os pendentes na ordem original.

## 8.6 Cena 5 — Conflito: a última escrita vence

1. Pare o integrador.
2. No desktop, mude o percentual da etapa para 70 % (às 10:00, por exemplo).
3. Depois, pela API, mude a mesma etapa para 80 % (10:01).
4. Suba o integrador. O terminal 2 mostra a edição da API aplicada no SQLite e a do desktop **descartada**:
   `[BD1 → BD2] UPDATE Etapa id=… — descartado: o destino já tem versão mais recente (última escrita vence)`.
5. Os dois bancos terminam com 80 % (desktop: **Atualizar tela**; API: `GET /api/etapas/{id}`).

## 8.7 Cena 6 — Duplicata e mensagens mortas

- **Duplicata:** publique duas vezes o mesmo evento no canal (`redis-cli PUBLISH crud-channel '<json>'`, com o
  mesmo `eventId`). O segundo aparece como `evento repetido (eventId=…), descartado`.
- **Fora de ordem / reprocessamento:** um evento de etapa cuja obra ainda não existe no destino falha com
  `nova tentativa em 1 s`; quando a obra chega, a nova tentativa aplica a etapa.
- **Mensagens mortas:** um texto que não é evento (`redis-cli PUBLISH crud-channel 'abc'`) vai direto para as
  mensagens mortas:

  ```bash
  mvn -pl integrador exec:java -Dexec.args=mensagens-mortas      # lista com o erro e o instante
  mvn -pl integrador exec:java -Dexec.args=reprocessar-mortas    # devolve para a fila
  ```

## 8.8 O que observar

| Garantia | Onde se vê |
|---|---|
| O canteiro funciona sem rede | cena 4: CRUD normal com o Redis parado |
| Nenhuma escrita se perde | cenas 3 e 4: contagem de pendentes e entrega depois |
| Sincronização nos dois sentidos | cenas 1 e 2 |
| Sem eco | cena 2: aplicar no SQLite não gera evento de volta |
| Conflito resolvido de forma determinística | cena 5 |
| Idempotência e reprocessamento | cena 6 |
