# AGENTS.md

Guia para qualquer agente de IA que trabalhe neste repositório. Leia este arquivo inteiro antes de qualquer tarefa e siga as referências antes de escrever código.

## 1. Como trabalhar

- **A documentação manda.** Antes de implementar, leia os documentos listados na seção 2 que tocam a tarefa. O agente trabalha a partir do que está documentado, não de suposições.
- **Nunca decidir sozinho.** Se o que você pretende fazer não está previsto na documentação ou vai contra ela, pare e pergunte ao humano responsável pela sessão. Só siga com orientação.
- **Inconsistência encontrada = pergunta.** Se dois documentos se contradizem, ou se o código diverge da documentação, descreva a inconsistência ao humano. Não corrija documentação nem código por conta própria.
- **Fora deste projeto, nada sem autorização.** Não altere arquivos, repositórios, contas ou configurações fora desta pasta sem pedir. Ao pedir, explique claramente o motivo.
- **Registrar a sessão.** Ao fim de cada sessão, crie ou atualize o relatório em `desenvolvimento/sessoes/AAAA-MM-DD.md` (ver `desenvolvimento/README.md`).

## 2. Mapa da documentação

| Assunto | Documento |
|---|---|
| Produto, requisitos e regras de negócio | [docs/produto/prd.md](docs/produto/prd.md) |
| Arquitetura e system design | [docs/arquitetura/system-design.md](docs/arquitetura/system-design.md) |
| Modelo de dados e migrações | [docs/arquitetura/modelo-de-dados.md](docs/arquitetura/modelo-de-dados.md) |
| Padrões de código e camadas | [docs/padroes/codigo.md](docs/padroes/codigo.md) |
| Testes | [docs/padroes/testes.md](docs/padroes/testes.md) |
| Segurança, segredos e DevSecOps | [docs/padroes/seguranca.md](docs/padroes/seguranca.md) |
| Ambientes (dev e prod), logs e observabilidade | [docs/infra/ambientes.md](docs/infra/ambientes.md) |
| LGPD e legislação | [docs/legal/lgpd.md](docs/legal/lgpd.md) |
| Decisões de arquitetura (ADRs) | [docs/decisoes/](docs/decisoes/) |
| Fases de desenvolvimento e relatórios de sessão | [desenvolvimento/README.md](desenvolvimento/README.md) |

Índice geral: [docs/README.md](docs/README.md).

## 3. Git e GitHub

- **Commit, push, PR e merge só com autorização explícita do humano**, a cada vez. Única exceção (29/12/2026): com o plano da etapa aprovado pelo humano, o Agente Supervisor Backend faz commit, push e PR de cada tarefa desse plano assim que o QA backend aprovar. O merge é sempre do humano.
- **Sem co-autoria de IA.** Não adicionar `Co-Authored-By` de agente nem rodapés do tipo "Generated with" em commits ou PRs.
- **Commits e PRs tipificados.** A mensagem do commit e o título do PR seguem `tipo: descrição` ou `tipo(escopo): descrição`, em português, com o módulo ou assunto como escopo opcional. Exemplo: `feat(restaurantes): adiciona busca por cidade`. Quebra de contrato leva `!` antes dos dois-pontos. Tipos:
  - `feat`: funcionalidade nova;
  - `fix`: correção de bug;
  - `hotfix`: correção urgente de algo já em produção;
  - `docs`: só documentação;
  - `refactor`: mudança interna sem alterar comportamento;
  - `test`: só testes;
  - `perf`: desempenho;
  - `build`: build e dependências;
  - `ci`: workflows de CI;
  - `chore`: manutenção que não cabe nos outros tipos.
- Não pedir review de PR a ninguém por enquanto.
- Nada de `push --force` ou merge direto na `main`; tudo entra por PR com a CI verde.
- **Limpeza de branches:** depois que o PR de um branch foi aprovado e mesclado, a `main` local é atualizada e o branch local é apagado. Use `git branch -d`; se o PR foi mesclado com squash, o Git recusa, e então só use `git branch -D` depois de conferir que `git diff main <branch>` não mostra diferença. Branches remotos não são apagados: a limpeza é só local, ao terminar a tarefa, e o GitHub fica com "Automatically delete head branches" desligado. Nunca apagar branch com trabalho não mesclado sem perguntar ao humano.
- Nunca commitar chaves, tokens, senhas ou arquivos `.env`.

## 4. Estrutura de pastas (Spring Modulith)

O projeto é organizado **por módulo de negócio, não por camada**. Não existem pastas globais `controller/`, `service/` ou `repository/`: cada módulo tem as próprias camadas dentro dele. O Spring Modulith verifica as regras abaixo no `architecture/ModularityTest`, e o build falha se alguma for quebrada.

```text
br.com.tastebook/
  TastebookApplication.java, SecurityConfig.java, OpenApiConfig.java   configuração geral
  <modulo>/                           um módulo por assunto do negócio
    <Modulo>Controller.java           implementa docs/<Modulo>Api
    <Modulo>Service.java
    <Modulo>Repository.java
    <ClassePublica>.java              API do módulo para os outros módulos
    domain/                           entidades JPA, enums e projeções
    dto/                              requests e responses (records)
    docs/                             interface <Modulo>Api com a documentação OpenAPI
    internal/                         apoio usado só dentro do módulo
  exception/                          módulo técnico: ApiException, ErrorType, GlobalExceptionHandler
  ratelimit/                          módulo técnico: RateLimiter, RateLimitPolicy
  comum/                              módulo técnico: CurrentUser, PageResponse, SearchTerms, PlainText, VisibleText, SafeText, Cursor, CursorPage
```

Regras:

1. **Cada pacote logo abaixo de `br.com.tastebook` é um módulo.** Módulos de negócio previstos: `contas`, `localidades`, `social`, `restaurantes`, `visitas`, `feed`, `ranking`, `moderacao`. Módulos técnicos: `exception`, `ratelimit`, `comum`. Criar um módulo que não está nesta lista exige perguntar ao humano.
2. **A raiz do módulo é a API pública.** Só as classes no pacote raiz do módulo (por exemplo `contas.AdminGuard`, `comum.CurrentUser`, `ratelimit.RateLimiter`) podem ser usadas por outros módulos. Deixe `public` apenas o que outro módulo realmente precisa; controller, service e repository ficam com visibilidade de pacote.
3. **Subpacotes são internos.** `domain/`, `dto/`, `docs/` e `internal/` só são usados pelo próprio módulo. Um módulo nunca usa a entidade, o repository ou o DTO de outro: ele chama uma classe pública desse módulo, que devolve o dado de que precisa. A única exceção aprovada, e o que rever antes de mexer nela, está em "Pontos críticos para mudanças" no [modelo de dados](docs/arquitetura/modelo-de-dados.md).
4. **Sem dependência circular entre módulos.** Se `visitas` depende de `contas`, `contas` não pode depender de `visitas`.
5. **Reação a algo de outro módulo é por evento.** Quando um módulo precisa avisar outros (por exemplo, conta excluída), ele publica um evento do Spring (`ApplicationEventPublisher`) e quem se interessa escuta (`@ApplicationModuleListener`). Como isso envolve execução assíncrona, avise o humano antes de implementar o primeiro evento.
6. **Testes seguem o módulo:** `unit/<modulo>/` e `integration/<modulo>/`.
7. **Na dúvida sobre em qual módulo algo fica, ou se o `ModularityTest` acusar uma dependência que parece necessária, pergunte ao humano** em vez de mover classes ou abrir exceções.

## 5. Regras de código (resumo)

O detalhe está em [docs/padroes/codigo.md](docs/padroes/codigo.md). Em resumo:

- SOLID, design patterns quando resolvem um problema real, e padrão criacional adequado à implementação. Nada de overengineering.
- Camadas: controller recebe e responde, service tem a regra de negócio, repository fala com o banco. Service não monta consultas nem persiste "na mão": acesso a dados sempre por métodos do repository, preferindo `@Query`.
- Endpoints de lista sempre paginados. Entrada e saída sempre por DTOs (requests e responses), nunca entidades expostas.
- Todo endpoint documentado no OpenAPI por uma interface `<Modulo>Api` em `docs/` que o controller implementa (detalhe em `docs/padroes/codigo.md`).
- Métodos pequenos e legíveis, uma responsabilidade cada. Sem "god methods".
- Injeção de dependência por construtor.
- **Sem comentários no código.** Se um comentário parecer necessário, sugira ao humano e peça antes.
- Erros tratados pelo `exception/GlobalExceptionHandler`, com `ApiException` + `ErrorType`, sem criar uma exceção por caso.
- Logs com semântica correta: `info` para o que deu certo, `warn` para o que não ocorreu como esperado, `error` para falhas do sistema.
- Métodos HTTP e status corretos; rotas protegidas com o princípio do menor privilégio.
- Se a implementação envolver threads, concorrência ou execução assíncrona, avise o humano antes.

## 6. Testes

Todo código novo ou alterado vem com testes criados ou atualizados. Unitários para funções simples; integração (ponta a ponta, com Testcontainers) para fluxos e endpoints sensíveis.

Os testes são organizados em pastas por tipo e, dentro delas, por módulo: `unit/<modulo>/`, `integration/<modulo>/`, `architecture/` e `support/` (apoio compartilhado). Detalhe em [docs/padroes/testes.md](docs/padroes/testes.md).

## 7. Segurança e dados

- **Segurança é parte de construir a classe, não um passo depois.** Ao criar controller, DTO, entidade ou upload, o agente aplica a seção "Implementação segura" de [docs/padroes/seguranca.md](docs/padroes/seguranca.md):
  - Spring Validation em todos os campos de DTOs e entidades, com limites de tamanho e faixa, mais `check` no banco.
  - Consultas sempre parametrizadas, contra SQL injection.
  - Rate limiting nas rotas de escrita e nas rotas caras, limite de corpo e paginação com máximo, contra abuso, DoS e DDoS.
  - Upload de foto só de imagem real (tipo conferido pelos bytes, não pela extensão), com tamanho e dimensões máximos, sem arquivos compactados, PDF ou SVG, e sem decodificar nada antes de checar tamanho, para não esgotar a memória do servidor.
  - Qualquer outro vetor de ataque percebido durante a implementação também é tratado, e o humano é avisado.
- Segredos só em variáveis de ambiente, sem valores no código, também no frontend. Modelo em `.env.example`.
- Questões de LGPD, proteção e armazenamento de dados: consultar o fork [rafelms/leis](https://github.com/rafelms/leis), sempre atualizando o fork a partir do repositório de origem antes de usar a informação. Procedimento em [docs/legal/lgpd.md](docs/legal/lgpd.md).

## 8. Comandos

O build exige JDK 21 e o Docker em execução (Testcontainers e Docker Compose).

Windows:

```powershell
$env:JAVA_HOME = "C:\Users\Rafael\.jdks\ms-21.0.10"; .\mvnw.cmd verify
```

Linux:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw verify
```

- `test` roda só os testes unitários e de arquitetura, sem Docker.
- `verify` compila e roda testes unitários e de integração.
- A aplicação roda com o perfil `dev` por padrão, subindo o Postgres do `compose.yaml`.
