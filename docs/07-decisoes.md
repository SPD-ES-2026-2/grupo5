# Decisões arquiteturais

Formato: contexto → decisão → consequências.

## D1 — Identificadores UUID gerados na aplicação
**Contexto:** registros são criados de forma independente no SQLite (offline) e no MongoDB.
**Decisão:** `id` = UUID v4 como `String`, gerado por quem cria o registro.
**Consequências:** sem colisão na sincronização; chaves maiores que inteiros (irrelevante neste volume).

## D2 — Exclusão lógica (`excluido`) em todas as entidades
**Contexto:** uma exclusão física não deixa rastro para propagar nem para resolver conflito com uma edição concorrente.
**Decisão:** soft delete com `atualizadoEm` atualizado; consultas padrão filtram excluídos.
**Consequências:** o banco cresce; índices únicos consideram só não excluídos (índice parcial no Mongo, verificação no serviço no SQLite).

## D3 — Núcleo `comum` sem framework
**Contexto:** desktop e API precisam das mesmas regras; duplicar gera divergência.
**Decisão:** regras puras, DTOs e contrato de eventos num módulo Java simples.
**Consequências:** regras testáveis sem banco; cada lado mapeia sua entidade de/para DTO.

## D4 — Alvará embutido no MongoDB, tabela própria no SQLite
**Contexto:** relação 1:1, pequena e sempre lida junto da obra.
**Decisão:** subdocumento `obras.alvara` no Mongo; tabela `alvara` com `obra_id UNIQUE` no SQLite.
**Consequências:** leitura da obra em uma consulta no Mongo; o integrador precisa transformar evento de entidade ↔ atualização de subdocumento (demonstra a diferença relacional x documental).

## D5 — Demais relações por referência no MongoDB
**Contexto:** etapas, ocorrências e consumos crescem sem limite e são editados isoladamente (inclusive pelo canteiro).
**Decisão:** coleções separadas com o id do pai.
**Consequências:** documentos pequenos, sem disputa de escrita no documento da obra; agregações exigem mais de uma consulta.

## D6 — Padrão Transactional Outbox
**Contexto:** Redis Pub/Sub não armazena mensagens e o canteiro fica offline.
**Decisão:** gravar o evento na mesma transação da escrita (SQLite) e publicar de forma assíncrona; na API, guardar em `outbox` quando a publicação falha.
**Consequências:** nenhuma escrita deixa de ser sincronizada; entrega "pelo menos uma vez" → integrador idempotente.

## D7 — Conflitos: última escrita vence, empate favorece o escritório
**Contexto:** as duas pontas podem editar o mesmo registro entre sincronizações.
**Decisão:** comparar `atualizadoEm`; empate → `BD2`.
**Consequências:** simples e determinístico; pode descartar uma edição legítima (registrada em log). Depende de relógios razoavelmente corretos.

## D8 — Formato de evento compatível com o tutorial da disciplina
**Contexto:** o material de referência usa `CrudOperation` (`entity`, `operation`, `source`, `data`, `timestamp`) no canal `crud-channel`, com Gson.
**Decisão:** manter esses campos e nomes, acrescentando `eventId` e `schemaVersion`.
**Consequências:** alinhado ao material da disciplina e com o mínimo necessário para idempotência e evolução do contrato.

## D9 — Unicidade só entre registros não excluídos, com índices únicos parciais
**Contexto:** com exclusão lógica, uma restrição `UNIQUE` comum continua contando o registro excluído e impede, por
exemplo, cadastrar um novo alvará para a obra cujo alvará foi excluído ou recadastrar um CPF.
**Decisão:** toda regra de unicidade vale só entre não excluídos. No SQLite, índices únicos parciais
(`CREATE UNIQUE INDEX ... WHERE excluido = 0`), criados pelo `Banco`; no MongoDB, índices com `partialFilterExpression`.
Os repositórios/serviços verificam antes de gravar para devolver uma mensagem amigável; o índice é a garantia final.
**Consequências:** o ORMLite não declara índices parciais, então essa é a única DDL escrita à mão (junto com os PRAGMAs).
Na etapa 2, dois alvarás criados offline nas duas pontas para a mesma obra colidem no índice e o evento vai para a
fila de reprocessamento/DLQ, onde fica visível para correção manual.

## D10 — Alvará: substituir mantém o id; excluir é lógico também no subdocumento
**Contexto:** `PUT /obras/{id}/alvara` "cria ou substitui". Gerar um id novo a cada substituição criaria, no SQLite,
um segundo alvará para a mesma obra; remover o subdocumento (`$unset`) na exclusão deixaria o integrador sem
`atualizadoEm` para aplicar "última escrita vence".
**Decisão:** substituir um alvará ativo atualiza o registro existente (mesmo id); só se gera id novo quando a obra não
tem alvará ativo. No MongoDB a exclusão marca `alvara.excluido = true` em vez de remover o subdocumento.
**Consequências:** o mesmo alvará tem o mesmo id nos dois bancos durante toda a sua vida, e a exclusão lógica é
uniforme em todo o sistema.

## D11 — `BigDecimal` como texto no evento e como número na API REST
**Contexto:** o evento é serializado com Gson; a API, com Jackson.
**Decisão:** no evento (`GsonFactory`) `BigDecimal` vai como texto (`"12.50"`), preservando escala e evitando qualquer
passagem por ponto flutuante entre bancos. Na API vai como número JSON, que é o esperado por clientes REST.
**Consequências:** os dois formatos são intencionais e cada um fica restrito à sua fronteira.

## D12 — Versões: tutorial nos módulos sem Spring, BOM do Spring Boot na API
**Contexto:** o tutorial da disciplina usa Lettuce 6.7 e Gson 2.11; o Spring Boot 4.1 gerencia Lettuce 7 e Netty 4.2,
e o Lettuce 6.7 foi compilado contra Netty 4.1.
**Decisão:** `comum`, `persistencia-orm`, `desktop` e `integrador` usam as versões do tutorial (Lettuce 6.7.1,
Gson 2.11.0). O módulo `api` usa as versões gerenciadas pelo BOM do Spring Boot (inclusive Lettuce e Gson).
**Consequências:** cada processo tem um conjunto de bibliotecas coerente; a API de cliente do Lettuce usada
(`RedisClient`, `connect().sync().publish`) é a mesma nas duas versões.

## D13 — JUnit Jupiter 6 em todos os módulos
**Contexto:** o Spring Boot 4.1 traz o JUnit Jupiter 6, sucessor direto do JUnit 5 (mesmo modelo de programação,
mesmas anotações `@Test`, `@DisplayName`, `@Tag`).
**Decisão:** usar a mesma versão do JUnit Jupiter (6.0.x) em todos os módulos, alinhada à do Spring Boot.
**Consequências:** um único conjunto de bibliotecas de teste no projeto, sem conflito de versões no módulo `api`.

## D14 — Reenvio do outbox da API já na etapa 1
**Contexto:** o desktop já reenvia o outbox a cada 10 s na etapa 1; deixar a API só com "publicação simples"
faria eventos do escritório se perderem quando o Redis estivesse fora.
**Decisão:** a API grava em `outbox` (MongoDB) o evento cuja publicação falhou e um `@Scheduled` tenta de novo a cada 15 s.
**Consequências:** os dois lados têm a mesma garantia de "pelo menos uma vez" já na etapa 1.

## D15 — Aplicadores descobertos pelo `ServiceLoader`
**Contexto:** o integrador precisa escrever nos dois bancos, mas acoplá-lo em tempo de compilação ao ORMLite e ao
driver do MongoDB misturaria responsabilidades e prenderia a evolução de um banco à do outro.
**Decisão:** a interface `Aplicador` (e o `ProvedorAplicador` que o cria) fica em `comum`; `persistencia-orm` e
`persistencia-odm` registram suas implementações em `META-INF/services` e entram no `integrador` como dependências
`runtime`. O integrador carrega o que estiver no classpath com `java.util.ServiceLoader`.
**Consequências:** o integrador compila e é testado sem nenhum banco (com aplicadores falsos); cada aplicador é
testado no seu próprio módulo; um banco novo seria só mais um provedor.

## D16 — Módulo `persistencia-odm` com o driver oficial do MongoDB
**Contexto:** a API usa Spring Data MongoDB, mas o integrador é um processo Java simples (como no tutorial), sem Spring.
**Decisão:** criar o módulo `persistencia-odm` com o mapeamento objeto-documento feito sobre o MongoDB Java Driver
(sync), convertendo os DTOs de `comum` (records) para o **mesmo formato de documento que o Spring Data grava**
(`_id`, datas como `Date`, `BigDecimal` como `Decimal128`, enums pelo nome, nulos omitidos).
**Consequências:** a API lê sem adaptação o que o integrador gravou, e vice-versa; o integrador continua leve.
As atualizações usam `$set`/`$unset` campo a campo para preservar o subdocumento `alvara` e o `_class` do Spring.

## D17 — `PUBLISH` sem assinantes é tratado como "não entregue"
**Contexto:** o Redis Pub/Sub descarta a mensagem se ninguém estiver assinando o canal; o `PUBLISH` responde
quantos assinantes a receberam. Na etapa 1 a resposta era ignorada, então eventos se perdiam com o integrador fora.
**Decisão:** resposta `0` é falha de entrega: o desktop mantém o evento no outbox e mostra "Integrador offline";
a API lança `SemAssinantesException` e o evento fica no outbox do MongoDB. Os dois reenviam nas rodadas seguintes.
**Consequências:** o integrador pode ser reiniciado ou ficar fora do ar sem perda de eventos; o custo é a
dependência de haver um único tipo de assinante no canal (o integrador), que é o caso do projeto.

## D18 — Fila de reprocessamento como *sorted set* no Redis
**Contexto:** o plano inicial previa uma lista (`LPUSH`) para os eventos com falha, mas cada item tem um horário
diferente para a próxima tentativa (*backoff*).
**Decisão:** `canteiro:sync:retry` é um *sorted set* cujo *score* é o instante da próxima tentativa; o integrador
retira só os vencidos (`ZRANGEBYSCORE` + `ZREM`, processando apenas o que conseguiu remover). As mensagens mortas
continuam numa lista (`canteiro:sync:dlq`).
**Consequências:** a espera de um item não atrasa os outros, a fila sobrevive a reinícios do integrador e duas
instâncias não processariam o mesmo item.

## D19 — Uma única thread aplica os eventos
**Contexto:** o Lettuce entrega as mensagens na thread de I/O da conexão; aplicar ali bloquearia a conexão, e
aplicar em paralelo poderia inverter eventos do mesmo registro.
**Decisão:** o receptor só enfileira a mensagem num executor de uma thread, que também roda os reprocessamentos.
**Consequências:** ordem de chegada preservada e nenhuma disputa entre eventos; a vazão é suficiente para o volume
de um diário de obra.

## D20 — Aviso de alterações recebidas em vez de recarregar as telas
**Contexto:** o integrador grava no SQLite enquanto o desktop está aberto; recarregar a tela sozinho poderia
apagar o que o usuário está digitando.
**Decisão:** cada registro aplicado pelo integrador grava, na mesma transação, uma linha em `recebimento_remoto`.
O desktop consulta essa tabela a cada 3 s e mostra "N alterações recebidas do escritório" com o botão
"Atualizar tela" (formulários de cadastro novo não são recarregados).
**Consequências:** o usuário decide quando ver os dados novos; a tabela é limpa pelo integrador (registros com mais
de 7 dias).

## D21 — Testes ponta a ponta em módulo próprio
**Contexto:** o teste do caminho completo precisa do desktop, do integrador e dos dois aplicadores ao mesmo tempo,
e nenhum desses módulos pode depender dos outros só por causa de teste.
**Decisão:** módulo `testes-e2e`, só com testes, que monta o lado do canteiro e o integrador no mesmo processo
com Redis e MongoDB em contêineres (tag `integracao`).
**Consequências:** o grafo de dependências dos módulos de produção não muda; `mvn clean verify` continua rodando sem
Docker.
