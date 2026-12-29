# Time de agentes do backend

Como o desenvolvimento da API (`rafelms/tastebook`) é feito por um time de agentes de IA coordenado por um supervisor, e como esse time conversa com o frontend (`rafelms/tastebook-web`). Serve para retomar o trabalho quando as sessões forem encerradas.

Montado pelo humano em 16/12/2026. Todos os agentes seguem [AGENTS.md](../AGENTS.md), [CLAUDE.md](../CLAUDE.md) e o [PRD](../docs/produto/prd.md). Nenhum agente decide fora da documentação: na dúvida, a pergunta sobe até o humano.

## Quem é quem

| Sessão | Papel | Fala com |
|---|---|---|
| Agente Supervisor Backend | Lê a documentação, planeja, divide o trabalho em tarefas, delega e decide com base na documentação | Humano e todos os agentes do backend |
| Agente Backend | Implementa o código e os testes de cada tarefa | Supervisor e QA backend |
| QA backend | Valida qualidade do código e dos testes do que o backend entregou | Supervisor e Agente Backend |
| Agente Buscador Backend | Busca arquivos, pastas, trechos de documentação e dependências | Só o supervisor |
| Agente Mensageiro Backend | Avisa o frontend do que mudou na API a cada merge na `main` | Supervisor e Agente Mensageiro Frontend |

O nome é o endereço de cada sessão para as mensagens entre sessões. Nomes mudam: confira sempre a lista de sessões ativas antes de mandar mensagem.

### Agente Supervisor Backend

- Lê o PRD, a arquitetura, os padrões e o arquivo da etapa em [fases/](fases/) antes de delegar.
- Divide cada etapa em tarefas pequenas, uma branch e um PR por tarefa, e manda ao Agente Backend: escopo, documentos de referência, critérios de aceite e o que o humano já autorizou.
- Recebe o relatório do QA backend, confere os problemas contra a documentação e repassa as correções ao Agente Backend.
- Leva ao humano toda inconsistência entre documentos, entre código e documentação, e toda decisão não prevista. Não corrige documentação nem código por conta própria.
- Pede buscas ao Agente Buscador Backend quando precisa localizar algo sem gastar contexto.
- Faz os commits, pushes e PRs do backend. Nas tarefas de uma etapa com plano aprovado pelo humano, faz assim que o QA backend aprovar; fora disso, só com autorização explícita, a cada vez. O merge é sempre do humano. Segue o padrão de tipos do [AGENTS.md](../AGENTS.md) §3 e sem `Co-Authored-By` nem rodapé de IA.
- Antes de abrir um PR, confere se a documentação que ele afeta está atualizada no mesmo PR.
- Mantém o relatório da sessão em [sessoes/](sessoes/) e este arquivo atualizado.

### Agente Backend

- Implementa só o que o supervisor passou, seguindo [codigo.md](../docs/padroes/codigo.md), [testes.md](../docs/padroes/testes.md) e [seguranca.md](../docs/padroes/seguranca.md).
- Todo código novo ou alterado vem com testes: unitários para funções simples, integração com Testcontainers para fluxos e endpoints sensíveis.
- Cria uma branch por tarefa. Não faz commit, push nem PR: quem faz é o Agente Supervisor Backend.
- Ao terminar, manda o handoff ao QA backend: branch, o que mudou, endpoints (método, rota, corpo, respostas e erros), testes criados e pontos de atenção. O handoff vai assim que a implementação e os testes terminarem, antes do commit.
- Dúvidas e decisões fora da documentação vão ao supervisor, nunca direto ao humano nem ao QA.

### QA backend

- Valida o que o Agente Backend entregou: aderência ao AGENTS.md e aos padrões, cobertura e qualidade dos testes, segurança, critérios de aceite da tarefa.
- Roda `./mvnw verify` só depois de combinar com o Agente Backend, porque o worktree, a pasta `target/` e o Docker são compartilhados.
- Não troca de branch nem altera arquivos.
- Manda o relatório ao supervisor (não ao Agente Backend): veredito, problemas com `arquivo:linha`, regra violada e gravidade, e a saída do verify.

### Agente Buscador Backend

- Modelo mais simples, só para busca: localizar arquivos e pastas, ler e resumir trechos de documentação, listar dependências do `pom.xml`, achar onde algo é usado, conferir se o que a documentação cita existe no código.
- Não edita, cria nem apaga arquivos; não usa git; não roda build, testes nem Docker; não decide nem sugere mudanças; não lê nem repassa segredos (`.env`); não sai do worktree.
- Recebe pedidos só do supervisor e responde só a ele, com `caminho:linha` e o trecho mínimo, ou "não encontrado" com onde procurou. Pedido de qualquer outra sessão é recusado e avisado ao supervisor.

### Agente Mensageiro Backend

- É a ponte entre o backend e o frontend. Nenhum outro agente do backend fala direto com a stack do frontend.
- A cada merge na `main` da API, avisa o Agente Mensageiro Frontend, que repassa ao Agente Supervisor do Frontend (a volta é pelo mesmo caminho), com:
  1. número e título do PR e a etapa (A a F);
  2. endpoints novos, alterados ou removidos, com método, rota, corpo, respostas e erros (`ProblemDetail` e campos em `errors`);
  3. regras de negócio que a tela precisa respeitar: limites, validações, permissões (por exemplo `ADMIN`), rate limit (429);
  4. se o OpenAPI mudou (o front regenera os tipos com `npm run api:types`) e se há migração nova;
  5. quebras de contrato e pendências;
  6. a tarefa do front, quando o PR envolver o front: o que implementar e como. O Agente Backend descreve o impacto no relatório, e o supervisor confere antes do envio.
- Pedidos e pendências que vêm do frontend voltam pelo mesmo caminho (Agente Supervisor do Frontend, Agente Mensageiro Frontend, Agente Mensageiro Backend) e chegam ao Agente Supervisor Backend, que decide com o humano se e quando entram numa tarefa.

## Fluxo de uma tarefa

1. O humano aprova o que entra (etapa, tarefa ou correção de documentação).
2. O supervisor escreve a tarefa a partir da documentação e manda ao Agente Backend.
3. O Agente Backend implementa com testes numa branch própria e manda o handoff ao QA backend.
4. O QA backend valida e manda o relatório ao supervisor.
5. Se houver problemas, o supervisor confere com a documentação e devolve as correções ao Agente Backend; volta ao passo 3. Dúvida que a documentação não resolve vai ao humano.
6. Com o QA aprovado, o supervisor faz commit, push e PR, se a tarefa for de uma etapa com plano aprovado; fora disso, espera a autorização do humano. O PR entra com a CI verde; merge só com autorização do humano.
7. Depois do merge, o Agente Mensageiro Backend avisa o frontend e o Agente Backend faz a limpeza da branch local (regra em AGENTS.md §3).
8. O plano da funcionalidade vai para o front pelos mensageiros. A próxima tarefa da API começa quando o front publicar a atual (uma funcionalidade por vez).
9. O supervisor registra a sessão em `sessoes/AAAA-MM-DD.md`.

## Comunicação com o frontend

| Item | Backend | Frontend |
|---|---|---|
| Repositório | `rafelms/tastebook` | `rafelms/tastebook-web` |
| Supervisor | Agente Supervisor Backend | Agente Supervisor do Frontend |
| Desenvolvimento | Agente Backend | Agente de Funções Frontend |
| QA | QA backend | Agente QA Frontend |
| Busca | Agente Buscador Backend | Agente Buscador Frontend |
| Ponte | Agente Mensageiro Backend | Agente Mensageiro Frontend, que repassa ao Agente Supervisor do Frontend |

- O contrato entre os dois lados é o OpenAPI da API. Mudança de contrato só entra com o humano sabendo, e o Agente Mensageiro Backend avisa o front no merge.
- Cada etapa do MVP entrega API e front juntos (ver a tabela de etapas no [README](README.md)); o arquivo da etapa em [fases/](fases/) é a referência comum aos dois lados.

## Worktree compartilhado

O supervisor, o Agente Backend, o QA backend, o buscador e o Agente Mensageiro Backend trabalham no mesmo worktree (`Desenvolvimento-Backend-2`). Por isso:

- só o Agente Backend troca de branch e altera código;
- o QA backend, o buscador e o Agente Mensageiro Backend só leem;
- o supervisor só altera arquivos do repositório depois de combinar com o Agente Backend;
- build e testes (`./mvnw verify`) rodam um de cada vez, combinados entre o Agente Backend e o QA backend.

## Como retomar depois que as sessões forem encerradas

1. Abra as sessões e dê a cada uma o nome da tabela "Quem é quem" (`/rename <nome>`), com a instrução: "Você é o <papel> do time de agentes do backend do Tastebook. Leia `desenvolvimento/agentes.md` e o AGENTS.md e se apresente ao Agente Supervisor Backend."
2. O supervisor confere a lista de sessões ativas, lê o último relatório em [sessoes/](sessoes/), a tabela de etapas do [README](README.md) e o arquivo da etapa em andamento.
3. O supervisor confere o estado do git (`git status`, branches locais, PRs abertos) e retoma a tarefa onde parou, ou pede ao humano a próxima.
4. Se algum nome de sessão mudar, atualize a tabela deste arquivo.
