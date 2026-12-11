# Relatório de Contribuição

Aluno: Osmário Santos Lima Filho

## Etapa 1 (até dia 05/12/2026):

Como integrante 3 do projeto **Canteiro**, implementei a aplicação desktop em JavaFX, no padrão MVC, usada pelo mestre de obras no canteiro. A entrega entrou na `main` em 2 de dezembro de 2026 pelo [PR #3](https://github.com/SPD-ES-2026-2/grupo5/pull/3). O histórico do Git registra minha autoria como Osmario-Filho. Comecei pela spec da aplicação e pela camada de serviços, que executa os casos de uso sobre os repositórios do `persistencia-orm`. [fe1e400](https://github.com/SPD-ES-2026-2/grupo5/commit/fe1e400) · [be2d440](https://github.com/SPD-ES-2026-2/grupo5/commit/be2d440) · [Spec do desktop](../specs/desktop-javafx.md)

Fiz as telas em FXML com CSS, cada uma com seu controller: obras, etapas, equipe, funcionários, materiais e o painel com o resumo de cada obra. Escrevi os utilitários de navegação entre telas, a execução de tarefas em segundo plano, para não travar a interface, e os formatadores de data, moeda, CPF e telefone em pt-BR. [52c6d86](https://github.com/SPD-ES-2026-2/grupo5/commit/52c6d86) · [0f198df](https://github.com/SPD-ES-2026-2/grupo5/commit/0f198df)

O `PublicadorOutbox` lê os eventos pendentes do SQLite a cada 10 segundos e publica no Redis com Lettuce. Quando a publicação falha, o evento continua pendente e o número de tentativas aumenta. A barra de sincronização mostra ao usuário o estado do Redis e quantos eventos faltam enviar. Documentei as telas, a execução e os testes no README do módulo. [80d8c93](https://github.com/SPD-ES-2026-2/grupo5/commit/80d8c93) · [d714c79](https://github.com/SPD-ES-2026-2/grupo5/commit/d714c79) · [README do módulo](../../desktop/README.md)

## Etapa 2 (até dia 10/12/2026):

Como integrante 3, concluí o lado do canteiro na sincronização, no [PR #7](https://github.com/SPD-ES-2026-2/grupo5/pull/7). O desktop passou a ler a resposta do `PUBLISH`. Quando ninguém assina o canal, a barra mostra "Integrador offline" e o evento fica no outbox até o integrador voltar. O `MonitorRecebimentos` consulta a tabela de recebimentos a cada 3 segundos e mostra o aviso "N alterações recebidas do escritório", com o botão "Atualizar tela". As telas não recarregam sozinhas, para não apagar o que o usuário está digitando. [0e1a434](https://github.com/SPD-ES-2026-2/grupo5/commit/0e1a434) · [2f2fc7c](https://github.com/SPD-ES-2026-2/grupo5/commit/2f2fc7c)

Criei o módulo `testes-e2e`, que sobe Redis e MongoDB em contêineres e monta o lado do canteiro e o integrador no mesmo processo. Os seis cenários cobrem o caminho do canteiro para o escritório e o inverso, o integrador fora do ar, o conflito entre as duas pontas, a mensagem duplicada e o evento fora de ordem. [0bb74b8](https://github.com/SPD-ES-2026-2/grupo5/commit/0bb74b8) · [Cenários](../../testes-e2e/README.md)

Também escrevi o roteiro da demonstração ao vivo, com seis cenas que repetem os cenários dos testes ponta a ponta, e atualizei o README do desktop. O README registra 83 testes sem falhas e 63,3% de cobertura de linhas no módulo, com 98,5% no pacote de serviços. As ações de clique das telas não têm teste automatizado. [85f958f](https://github.com/SPD-ES-2026-2/grupo5/commit/85f958f) · [bdebd8c](https://github.com/SPD-ES-2026-2/grupo5/commit/bdebd8c) · [Roteiro de demonstração](../08-demonstracao.md)

**Status: Pronto.** O escopo da Etapa 2 entrou na `main` em 8 de dezembro de 2026. [Relatório no repositório](osmario-santos-lima-filho.md)
