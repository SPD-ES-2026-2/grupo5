# desktop — JavaFX (MVC + CRUD), offline

Aplicação usada **no canteiro de obras**. Faz o CRUD completo do diário de obra (obras, alvará, etapas,
ocorrências, funcionários, alocações, materiais e consumos) sobre o SQLite local do módulo `persistencia-orm`,
funciona **sem rede** e publica no Redis, quando ele está acessível, os eventos que cada escrita deixou no outbox.

Especificação: [`docs/specs/desktop-javafx.md`](../docs/specs/desktop-javafx.md).

## Estrutura MVC

```
br.ufg.inf.canteiro.desktop
├── Launcher          main() que chama Application.launch (evita o erro de módulo do JavaFX no jar)
├── App               Application: abre o Contexto, carrega a MainView, inicia o publicador, fecha tudo no stop()
├── Contexto          raiz de composição: Banco → Repositorios → services, PublicadorOutbox, Tarefas, Navegacao
├── model/            view-models das tabelas e cartões (LinhaObra, LinhaAlocacao, LinhaConsumo, CartaoObra);
│                     as entidades e DTOs vêm de comum e persistencia-orm
├── service/          casos de uso (ObraService, AlvaraService, EtapaService, OcorrenciaService, FuncionarioService,
│                     AlocacaoService, MaterialService, ConsumoService, ResumoService): recebem Repositorios + Clock,
│                     normalizam a entrada e delegam aos repositórios; não dependem de JavaFX
├── controller/       um controller por FXML; só lidam com a tela e chamam services
│                     (ControladorBase e ControladorDialogo concentram carga em segundo plano, gravação e exclusão)
├── sync/             PublicadorOutbox, interface PublicadorRedis e implementação Lettuce,
│                     MonitorRecebimentos (aviso de alterações recebidas do escritório)
└── util/             Formatadores (pt-BR), Alertas, Navegacao, Tarefas (Task fora da thread da interface),
                      LeitorFormulario / ValidacaoFormulario (erros por campo), Componentes, VisaoResumo
resources/br/ufg/inf/canteiro/desktop/view/   *.fxml e css/canteiro.css
```

Regras seguidas:

- **Controller nunca fala com repositório.** Tudo passa por um service, e os services são testados sem JavaFX.
- **Nada de banco na thread da interface.** Leituras e gravações rodam em `javafx.concurrent.Task`, numa única
  thread de fundo (`Tarefas`); o resultado volta para a interface no `onSucceeded`.
- **Composição sem framework.** O `Contexto` cria os objetos uma vez e é a fábrica de controllers do `FXMLLoader`
  (cada controller recebe o `Contexto` no construtor). A `Navegacao` troca o conteúdo da área central da `MainView`
  e abre os diálogos.

### Tratamento de erros

| Exceção | Na tela |
|---|---|
| `ValidacaoException` | borda vermelha e *tooltip* em cada campo inválido (mapeado pelo nome do campo do DTO); erros sem campo na tela vão para um alerta |
| `RegraDeNegocioException`, `EntidadeNaoEncontradaException` | `Alert` de aviso com a mensagem da regra |
| `PersistenciaException` e qualquer outra | `Alert` de erro com detalhes expansíveis; a falha é registrada no log |

Toda exclusão pede confirmação. A exclusão de obra e de etapa avisa que os registros filhos também serão excluídos
(exclusão lógica em cascata, feita pelo `persistencia-orm`).

## Telas

| Tela (FXML) | Conteúdo | Operações |
|---|---|---|
| `MainView` | menu lateral (Obras, Funcionários, Materiais, Painel), área central e barra de status "Redis online/offline · Integrador online/offline · N eventos pendentes" e aviso "N alterações recebidas do escritório · Atualizar tela" (atualizados a cada 3 s) | navegação |
| `ObrasListaView` | tabela (nome, cidade/UF, status, % geral, alvará), busca por nome e filtro de status | nova, abrir (duplo clique), excluir |
| `ObraDetalheView` | abas **Dados** · **Alvará** (1:1) · **Etapas** (1:N) · **Equipe** (alocações, N:M) · **Resumo** | CRUD de cada aba; obra nova libera as outras abas depois de salva |
| `EtapaDetalheView` | formulário da etapa, `Slider` + `Spinner` sincronizados para o percentual com prévia do status, abas **Ocorrências** (1:N) e **Materiais consumidos** (N:M) com custo total | CRUD de etapa, ocorrência e consumo |
| `FuncionariosView` | tabela (inativos esmaecidos) + formulário lateral; CPF e telefone formatados; lista das obras em que está alocado, com link para a aba Equipe | CRUD, inativar, reativar |
| `MateriaisView` | tabela + formulário | CRUD |
| `PainelView` | indicadores gerais e um cartão por obra com o `ResumoObra`: % geral, data prevista ajustada, custo de materiais, alvará | somente leitura |
| `AlocacaoDialog` | funcionário ativo, função na obra, período | criar, editar |
| `ConsumoDialog` | material, data, quantidade; mostra o custo calculado e avisa que o custo unitário é congelado na data | criar, editar |
| `OcorrenciaDialog` | data, hora, tipo, gravidade, dias de impacto, descrição | criar, editar |

Formatação brasileira em toda a interface: datas `dd/MM/aaaa`, moeda `R$ 1.234,56`, quantidades com vírgula
decimal. Os campos numéricos aceitam `1.234,56`, `1234,56` e `1234.56`.

## Como executar

Pré-requisito: `comum` e `persistencia-orm` instalados no repositório Maven local (`mvn install` na raiz).

```bash
mvn -pl desktop javafx:run
```

| Propriedade | Padrão | Uso |
|---|---|---|
| `canteiro.db.url` | `jdbc:sqlite:${user.home}/.canteiro/canteiro.sqlite` | arquivo SQLite usado |
| `canteiro.redis.url` | `redis://localhost:6379` | Redis onde os eventos são publicados |

```bash
mvn -pl desktop javafx:run -Dcanteiro.db.url=jdbc:sqlite:/tmp/obra.sqlite -Dcanteiro.redis.url=redis://localhost:6379
```

O `pom.xml` repassa as duas propriedades para a JVM da aplicação (o `javafx-maven-plugin` não faz isso sozinho);
vazias, valem os padrões. Os logs saem no console (SLF4J + Logback).

## Sincronização

O desktop **publica** os eventos do outbox; aplicar no SQLite o que vem do escritório é papel do `integrador`,
que grava no mesmo arquivo do desktop (`canteiro.db.url`).

1. Cada gravação feita pelos services grava, na mesma transação, um registro na tabela `outbox`
   (responsabilidade dos repositórios do `persistencia-orm`).
2. O `PublicadorOutbox` roda a cada 10 s numa thread própria: lê até 100 eventos pendentes em ordem de criação,
   publica cada `payload` no canal `crud-channel` e marca o evento como publicado.
3. **Offline** (Redis fora do ar): registra um `WARN`, incrementa `tentativas` do evento que falhou, mantém tudo
   pendente e encerra a rodada. A interface não trava e a barra de status mostra "Redis offline" com a contagem.
   A conexão Lettuce é criada sob demanda, com tempo limite de 2 s e sem reconexão automática, então a aplicação
   abre normalmente sem Redis.
4. **Online** de novo: a próxima rodada publica os pendentes na ordem original e a contagem volta a zero.
5. **Integrador fora do ar** (Redis no ar, mas ninguém assinando o canal): o `PUBLISH` responde `0` e a mensagem
   se perderia, então o evento continua pendente e a barra mostra "Integrador offline". Quando o integrador volta,
   a rodada seguinte entrega tudo. Sem pendentes, o publicador consulta `PUBSUB NUMSUB crud-channel`.
6. **Alterações do escritório**: cada registro que o integrador aplica no SQLite grava uma linha em
   `recebimento_remoto`. A janela consulta essa tabela a cada 3 s e mostra "2 alterações recebidas do escritório"
   com **Atualizar tela** (recarrega a tela atual com os dados novos) e **Dispensar**. A tela aberta não é
   recarregada sozinha, para não atrapalhar quem está preenchendo um formulário.

## Testes

```bash
mvn -pl desktop verify        # testes + relatório JaCoCo em desktop/target/site/jacoco
```

- Os services são testados com os repositórios reais sobre um SQLite novo em `@TempDir` e um relógio fixo
  (2026-12-02, America/Sao_Paulo). Não precisam de Docker nem de Redis.
- O `PublicadorOutboxTest` usa um `PublicadorRedis` falso (online, offline, sem assinantes, falha no meio da rodada) e confirma
  que a implementação Lettuce devolve "offline" rápido para um endereço sem Redis.
- O `TelasFxmlTest` carrega todos os FXML com a fábrica de controllers real e abre telas e diálogos com dados.
  Precisa de ambiente gráfico: sem tela, ou com `-Dcanteiro.testes.fx=false`, é ignorado.

### Resultados

| Classe de teste | Testes | O que cobre |
|---|---:|---|
| `ObraServiceTest` | 8 | criar/atualizar, normalização, status padrão, erro por campo, transições permitidas, busca e filtro, % geral e alvará na lista, exclusão em cascata |
| `EtapaServiceTest` | 9 | status derivado do percentual (parametrizado), recálculo ao mudar o percentual, próxima ordem, ordem repetida, fim após o fim da obra, exclusão |
| `AlocacaoServiceTest` | 6 | alocar e listar a equipe, período sobreposto, novo período após encerrar, funcionário inativo, campo sem funcionário, remover |
| `ConsumoServiceTest` | 7 | snapshot do custo, reajuste do material, novo snapshot ao trocar o material, linhas e custo da etapa, prévia de custo, quantidade inválida, exclusão |
| `FuncionarioServiceTest` | 6 | CPF e telefone só com dígitos, CPF inválido/repetido, busca com ou sem inativos, exclusão proibida com alocação, exclusão |
| `MaterialServiceTest` | 3 | criar, atualizar e buscar, unicidade nome + unidade, exclusão proibida com consumo |
| `AlvaraServiceTest` | 3 | criar e substituir o alvará da obra, situação, exclusão |
| `ResumoServiceTest` | 4 | resumo da obra (percentual, atraso, custo, equipe, alvará), cartões do painel, obra inexistente, editar/excluir ocorrência |
| `PublicadorOutboxTest` | 9 | publica em ordem e marca, offline mantém pendente e incrementa tentativas, falha no meio da rodada, sem assinantes = integrador offline e entrega quando volta, consulta de assinantes sem pendentes, só *ping* sem pendentes, limite de 100, agendamento e `close`, Lettuce sem Redis |
| `MonitorRecebimentosTest` | 3 | ignora o que chegou antes da abertura, conta os novos e zera ao marcar como vistos, não esconde o que ainda não foi contado |
| `FormatadoresTest` | 22 | datas, horas, moeda, decimais, percentuais, CPF, telefone, leitura de números em pt-BR, texto do aviso de recebidos |
| `TelasFxmlTest` | 3 | carga de todas as telas e diálogos, navegação, recarregar a tela atual (exceto cadastro novo) |
| **Total** | **83** | 0 falhas |

Cobertura (JaCoCo): **63,3 % das linhas** do módulo e 40,0 % dos ramos. Por pacote: `service` 98,5 %,
`sync` 82,5 %, `util` 66,7 %, `controller` 52,3 % (vem só do `TelasFxmlTest`; ações de clique não são automatizadas),
`model` 100 %.
