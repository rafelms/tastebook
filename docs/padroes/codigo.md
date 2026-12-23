# Padrões de código

## Princípios

- **SOLID** em toda classe nova. Cada classe tem uma responsabilidade; dependências entram por abstração quando há mais de uma implementação real.
- **Design patterns** quando resolvem um problema concreto (por exemplo Strategy para filtros do feed, Builder para objetos com muitos campos opcionais). Não criar padrão "para o futuro".
- **Padrão criacional adequado:** construtor para objetos simples, factory method estático quando há regras de criação, Builder (Lombok `@Builder`) para DTOs e objetos com muitos campos.
- **Sem overengineering.** A solução mais simples que atende o requisito documentado.
- **Legível para revisão humana.** Métodos curtos, nomes que dizem o que fazem, sem "god methods". Se um método faz duas coisas, vira dois.

## Estrutura de pastas

Um pacote por módulo de negócio dentro de `br.com.tastebook` (contas, localidades, social, restaurantes, visitas, feed, ranking, moderacao). Dentro de cada módulo:

```text
<modulo>/
  <Modulo>Controller.java
  <Modulo>Service.java
  <Modulo>Repository.java
  domain/        entidades JPA e enums do módulo
  dto/           requests e responses (records)
  docs/          interface <Modulo>Api com a documentação OpenAPI que o controller implementa
  internal/      classes que outros módulos não podem usar
```

Pacotes transversais: os módulos técnicos `exception/` (tratamento de erros), `ratelimit/` (limite de requisições) e `comum/` (usuário atual, resposta paginada, termos de busca, regras de texto e cursor), e as configurações (`SecurityConfig`, `OpenApiConfig`) na raiz. Um módulo só usa de outro o que está no pacote raiz desse módulo; subpacotes são internos. Dependência circular é proibida, e reação a algo de outro módulo é por evento. O `ModularityTest` garante essas regras. Regras completas em `AGENTS.md`, seção 4.

## Camadas

| Camada | Faz | Não faz |
|---|---|---|
| Controller | Recebe a requisição, valida o DTO (`@Valid`), chama o service, devolve o response com o status HTTP certo | Regra de negócio, acesso a repository |
| Service | Regra de negócio, transação (`@Transactional`), orquestra repositories, lança `ApiException` | Montar SQL, persistir ou buscar fora do repository, conhecer HTTP |
| Repository | Fala com o banco por métodos com `@Query` (JPQL ou SQL nativo) | Regra de negócio |

- O service nunca monta consultas nem filtra coleções grandes em memória: a busca e a persistência vão para um método do repository, preferindo `@Query` explícita, para o banco fazer o trabalho e o plano ser previsível.
- Entidades JPA nunca saem do service para o controller. O controller recebe e devolve DTOs.

## DTOs e responses

- DTOs como `record` em `dto/`, com nomes `<Acao><Recurso>Request` e `<Recurso>Response`.
- Validação com Bean Validation nos requests (`@NotBlank`, `@Size`, `@Min`, `@Max`).
- Conversão entidade para DTO num mapper do próprio módulo (método estático `from` no record ou classe `<Modulo>Mapper`).

## Paginação (obrigatória)

Todo endpoint que devolve lista é paginado. O tipo depende da finalidade do endpoint (decidido em 06/12/2026, ADR 0004):

| Tipo | Quando usar | Resposta | Exemplos |
|---|---|---|---|
| Cursor (`created_at`, `id`) | Rolagem infinita e listas que crescem sem limite, onde chega item novo enquanto a pessoa rola | `{ items, nextCursor }` | Feed, visitas de um restaurante, comentários, avaliações de um prato |
| Páginas numeradas (`Pageable`) | Listas menores em que total e número da página ajudam | `{ items, page, size, totalItems, totalPages }` | Ranking, restaurantes por filtro, busca, lista "Quero ir" |

- Páginas numeradas usam tamanho padrão 20 e máximo 50 (configurado em `application.yaml`). O cardápio do restaurante usa páginas numeradas.
- O cursor usa `comum.Cursor` e `comum.CursorPage`: texto opaco para o cliente, ligado à rota e ao recurso, com `created_at` em microssegundos. Cursor inválido ou de outra lista dá 400. A verificação não é uma assinatura: o cursor só indica a posição, e a consulta sempre filtra pelo recurso. O tamanho padrão é 20 e o máximo, 50.
- Na dúvida sobre qual tipo um endpoint novo deve usar, pergunte ao humano.

## Documentação da API (OpenAPI)

- Todo controller implementa uma interface `<Modulo>Api` no pacote `docs/` do módulo. A interface tem `@Tag` (um grupo por controller no Swagger), `@Operation` com resumo e descrição de cada endpoint e um `@ApiResponse` para cada status possível, com `ProblemDetail` nos erros.
- As restrições de validação dos parâmetros (`@Valid`, `@NotBlank`, `@Size`) ficam na interface, que é o contrato; o controller só tem as anotações de rota (`@GetMapping`, `@RequestBody`, `@PathVariable`).
- DTOs têm `@Schema` com descrição e exemplo em cada campo.
- Endpoint novo ou alterado só está pronto com a documentação atualizada; o `ApiDocsIntegrationTest` confere o documento gerado.
- O Swagger fica em `http://localhost:8080/swagger-ui.html`, só no perfil `dev`, com os grupos fechados ao abrir (`doc-expansion: none`). O botão "Authorize" recebe o access token do Supabase.

## Tratamento de erros

Toda falha esperada é uma `ApiException` com um `ErrorType`. O `exception/GlobalExceptionHandler` converte em `ProblemDetail` (RFC 9457) com o status do tipo.

```java
throw new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado");
```

| ErrorType | Status |
|---|---|
| `BAD_REQUEST` | 400 |
| `FORBIDDEN` | 403 |
| `RESOURCE_NOT_FOUND` | 404 |
| `CONFLICT` | 409 |
| `CONTENT_TOO_LARGE` | 413 |
| `BUSINESS_RULE` | 422 |
| `TOO_MANY_REQUESTS` | 429 |

- Não criar uma classe de exceção por caso. A mensagem específica vem do service.
- Um novo `ErrorType` só entra quando nenhum existente descreve o erro, com aprovação do humano.
- Erros inesperados viram 500 sem detalhes internos na resposta.

## HTTP

| Ação | Método | Sucesso |
|---|---|---|
| Ler | GET | 200 |
| Criar | POST | 201 com `Location` |
| Atualizar por completo | PUT | 200 |
| Atualizar parte | PATCH | 200 |
| Remover | DELETE | 204 |
| Ação sem recurso novo (curtir, seguir) | PUT ou DELETE idempotentes | 204 |

## Logs

| Nível | Quando |
|---|---|
| `info` | Algo importante aconteceu como esperado (visita publicada, conta excluída) |
| `warn` | Algo não ocorreu como esperado mas foi tratado (validação recusada, regra violada, acesso negado) |
| `error` | Falha do sistema ou de dependência (banco fora, erro inesperado) |
| `debug` | Detalhe útil só em desenvolvimento |

- Use `@Slf4j` e mensagens com parâmetros (`log.info("Visita publicada: visitId={}", id)`), nunca concatenação.
- Nunca logar token, senha, e-mail ou outro dado pessoal. Use ids.
- O formato é definido em `src/main/resources/logback-spring.xml`: texto legível no perfil `dev`, JSON (ECS) no perfil `prod`.

## Comentários

O código não tem comentários: eles desatualizam fácil. Se um trecho parecer precisar de comentário, primeiro tente um nome melhor ou um método extraído. Se ainda assim for necessário, sugira ao humano e peça antes.

## Concorrência

Threads, `@Async`, filas, agendamentos e qualquer execução concorrente precisam ser avisados ao humano antes de implementar.
