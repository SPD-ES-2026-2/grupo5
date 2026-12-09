# Spec — Módulo `desktop` (JavaFX, MVC, CRUD)

Pacote base: `br.ufg.inf.canteiro.desktop`. Depende de `comum`, `persistencia-orm`, JavaFX (controls, fxml), Lettuce
(só para o `PublicadorOutbox`).

## Arquitetura MVC

```
desktop/
├── App.java                 (javafx.application.Application; abre o Banco, inicia PublicadorOutbox, carrega MainView)
├── Launcher.java            (main que chama App — evita problemas de módulo do JavaFX no jar)
├── model/                   (Model = entidades/DTOs de comum + persistencia-orm; nada novo aqui além de view-models)
├── service/                 (casos de uso: ObraService, EtapaService, ...; orquestram repositórios + regras)
├── controller/              (um controller por FXML; só lida com tela e chama services)
├── view/                    (resources: *.fxml, css/canteiro.css, ícones)
├── Contexto.java            (raiz de composição: cria Banco, Repositorios, services, publicador; fábrica de controllers)
├── sync/PublicadorOutbox    (lê outbox pendente → publica no Redis → marca publicado)
├── sync/MonitorRecebimentos (conta as alterações recebidas do escritório para o aviso da janela — etapa 2)
└── util/                    (Alertas, Formatadores pt-BR de data/moeda, Navegacao, Tarefas (Task em segundo plano),
                              LeitorFormulario/ValidacaoFormulario (erros por campo), Componentes, VisaoResumo)
```

Regras:
- **Controller nunca fala com repositório**: sempre via service. Services são testáveis sem JavaFX.
- Erros de `ValidacaoException` destacam os campos inválidos no formulário (borda vermelha + tooltip);
  `RegraDeNegocioException` abre `Alert` de aviso.
- Operações de banco fora da *JavaFX Application Thread* (`javafx.concurrent.Task`) quando puderem demorar.
- Formatação brasileira: datas `dd/MM/yyyy`, moeda `R$ 1.234,56`.

## Telas

| Tela (FXML) | Conteúdo | Operações |
|---|---|---|
| `MainView` | Menu lateral (Obras, Funcionários, Materiais, Painel) + área central + barra de status de sincronização ("Redis online · Integrador offline · 3 eventos pendentes") + aviso "N alterações recebidas do escritório · Atualizar tela" (etapa 2) | navegação |
| `ObrasListaView` | `TableView` de obras (nome, cidade/UF, status, % geral, alvará) + busca por nome + filtro de status | novo, editar, excluir |
| `ObraDetalheView` | `TabPane`: **Dados** (formulário) · **Alvará** (1:1) · **Etapas** (tabela, 1:N) · **Equipe** (alocações, N:M) · **Resumo** | CRUD de cada aba |
| `EtapaDetalheView` | Formulário da etapa + `Slider`/spinner de percentual + abas **Ocorrências** (1:N) e **Materiais consumidos** (N:M) | CRUD de ocorrência e consumo |
| `FuncionariosView` | Tabela + formulário; mostra em quais obras está alocado | CRUD, inativar |
| `MateriaisView` | Tabela + formulário | CRUD |
| `PainelView` | Cards por obra com `ResumoObra`: % geral (ProgressBar), data prevista ajustada, custo de materiais, alvará | somente leitura |
| Diálogos | `AlocacaoDialog` (escolhe funcionário ativo, função, período), `ConsumoDialog` (escolhe material, quantidade; mostra custo calculado), `OcorrenciaDialog` (data, hora, tipo, gravidade, impacto, descrição) | criar/editar |

Uma obra nova pode começar como `PLANEJADA` ou `EM_ANDAMENTO`; ao editar, o combo de status oferece só o status
atual e as transições permitidas por `RegrasObra`. `-Dcanteiro.db.url`/`-Dcanteiro.redis.url` chegam à JVM do
`javafx:run` por `<options>` no `pom.xml` do módulo.

Prioridade para a etapa 1: Obras (com Alvará e Etapas), Funcionários, Materiais, Alocação, Ocorrência e Consumo
(todo o CRUD). `PainelView` e a barra de sincronização podem ficar para o fim da etapa 1.

## Sincronização no desktop (etapa 1)

- `PublicadorOutbox` roda a cada 10 s: busca até 100 registros de `outbox` com `publicado_em IS NULL` em ordem de
  `criado_em`, publica cada `payload` em `crud-channel` (Lettuce, conexão reutilizada) e marca publicado.
- Redis indisponível → loga em `WARN`, incrementa `tentativas`, mantém pendente. **Nunca** bloqueia a interface.
- Endereço do Redis: propriedade `canteiro.redis.url` (padrão `redis://localhost:6379`).
- Receber eventos remotos é papel do **integrador** (etapa 2), não do desktop.

## Sincronização no desktop (etapa 2)

- `PUBLISH` com resposta `0` (nenhum assinante no canal) significa **integrador fora do ar**: o Pub/Sub descartou
  a mensagem, então o evento continua pendente (incrementa `tentativas`) e a rodada para. Com o outbox vazio, o
  publicador consulta `PUBSUB NUMSUB crud-channel`. A barra mostra "Integrador online/offline" ao lado do Redis.
- O integrador grava `recebimento_remoto` a cada registro do escritório aplicado no SQLite. O `MainController`
  consulta `MonitorRecebimentos` a cada 3 s (fora da thread da interface) e, se houver novidades desde a última
  vez que o usuário as viu, mostra o aviso com **Atualizar tela** (recarrega a tela atual pela `Navegacao`) e
  **Dispensar**. As telas não são recarregadas sozinhas; formulários de cadastro novo não são recarregados, para
  não perder o que foi digitado. Só contam os recebimentos posteriores à abertura do programa.

## Testes mínimos

- Services com repositórios reais sobre SQLite temporário (são testes rápidos e pegam integração ORM real):
  `ObraServiceTest`, `EtapaServiceTest` (recalcula status), `AlocacaoServiceTest`, `ConsumoServiceTest`.
- `PublicadorOutboxTest` com um `PublicadorRedis` *fake* (interface) — publica pendentes; falha mantém pendente;
  `PUBLISH` sem assinantes mantém pendente e marca o integrador offline.
- `MonitorRecebimentosTest` — conta só os recebimentos novos; marcar como vistos zera o aviso.
- Formatadores pt-BR.
- Interface gráfica não exige teste automatizado (TestFX opcional).
