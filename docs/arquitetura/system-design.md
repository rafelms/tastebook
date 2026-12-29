# System design

Versão completa e diagrama: [Tastebook: system design inicial](https://claude.ai/artifact/QBJsDKREM9mZBxE5U4jSjG) (06/12/2026). Este arquivo resume o que vale para o código.

## Decisão central

Um único backend: API Spring Boot em **monolito modular** (Spring Modulith). O Supabase entra só como infraestrutura: Postgres gerenciado, Auth (login com e-mail e Google) e Storage (fotos). O web (React, PWA) fala só com o Spring para dados; o app Kotlin Multiplatform vai consumir a mesma API depois.

## Visão geral

```mermaid
flowchart LR
    web["Web React (PWA)<br/>Vercel"]
    app["App Kotlin Multiplatform<br/>(depois)"]

    subgraph supabase["Supabase (infraestrutura)"]
        auth["Auth<br/>e-mail e Google"]
        db[("Postgres 17<br/>pg_trgm, unaccent, RLS")]
        storage["Storage<br/>fotos"]
    end

    subgraph api["API Spring Boot (monolito modular), Render"]
        filters["Filtros<br/>limite do corpo, JWT"]
        modules["Módulos de negócio"]
    end

    web -- "login (SDK)" --> auth
    app -. "login (SDK)" .-> auth
    web -- "REST + access token" --> filters
    app -. "REST + access token" .-> filters
    filters -- "chaves públicas (JWKS, ES256)" --> auth
    filters --> modules
    modules -- "JPA, Flyway" --> db
    modules -. "URL assinada (fase de fotos)" .-> storage
    web -. "envio direto da foto" .-> storage
```

Linhas tracejadas são o que ainda não existe.

## Fluxo de uma requisição

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente (web)
    participant A as Supabase Auth
    participant F as RequestBodyLimitFilter
    participant S as Spring Security
    participant M as Controller e Service do módulo
    participant D as Postgres

    C->>A: login
    A-->>C: access token (JWT ES256)
    C->>F: requisição com Bearer token
    F->>F: corpo até 16 KB, senão 413
    F->>S: segue
    S->>A: busca o JWKS (com cache do Spring)
    S->>S: valida assinatura, emissor e audiência, senão 401
    S->>M: chama o endpoint
    M->>M: validação do DTO (400) e rate limit (429)
    M->>D: consulta pelo repository
    D-->>M: dados
    M-->>C: DTO de resposta ou ProblemDetail
```

## Camadas e responsabilidades

| Responsabilidade | Onde fica | Como |
|---|---|---|
| Login com e-mail e Google | Supabase Auth | O cliente usa o SDK do Supabase só para login e envia o access token ao Spring |
| Validar quem chama | Spring | OAuth2 Resource Server valida o JWT pelas chaves públicas (JWKS) do Supabase |
| Regras de negócio (notas, ranking, feed, moderação, limites) | Spring | Services de cada módulo |
| Acesso a dados | Spring | Repositories com `@Query`; feed com paginação por cursor |
| Busca por nome | Postgres | `pg_trgm` e `unaccent` |
| Fotos | Supabase Storage | O Spring emite URL assinada, o cliente envia direto, o Spring recria a imagem e registra só o caminho no banco ([ADR 0007](../decisoes/0007-fotos-e-moderacao.md)) |
| Mapa | Front | MapLibre com mapas abertos; rotas pelo link do Google Maps ([ADR 0008](../decisoes/0008-mapa-aberto.md)) |
| Base de restaurantes | Spring | Importação do Overture Maps, validada pela equipe ([ADR 0006](../decisoes/0006-importacao-de-restaurantes.md)) |
| Limite de envios (RF-39) | Spring | Limite por usuário |
| Excluir conta (LGPD) | Spring | Apaga dados e fotos, remove o usuário pela API admin do Auth e mantém só a guarda legal ([ADR 0009](../decisoes/0009-exclusao-de-conta-e-guarda-legal.md)) |
| Esquema do banco | Spring | Migrações Flyway no repositório |
| RLS | Postgres | Ligado sem políticas, só para fechar o acesso direto pelo Supabase |

## Módulos do Spring

Um pacote por módulo dentro de `br.com.tastebook`: contas, localidades, social, restaurantes, visitas, feed, ranking, moderação. Cada módulo tem controller, service, DTOs, domínio e repository. O teste `ModularityTest` verifica que um módulo não acessa o interior de outro.

```mermaid
flowchart TB
    subgraph raiz["br.com.tastebook (configuração geral)"]
        config["TastebookApplication, SecurityConfig,<br/>OpenApiConfig, RequestBodyLimitFilter"]
    end

    subgraph negocio["Módulos de negócio"]
        contas["contas<br/>perfil, AdminGuard"]
        localidades["localidades<br/>cidades do IBGE"]
        social["social"]
        restaurantes["restaurantes<br/>cadastro pela equipe, cozinhas, cardápio"]
        visitas["visitas<br/>publicação e leitura de visitas"]
        feed["feed<br/>visitas de todos"]
        ranking["ranking"]
        moderacao["moderacao"]
    end

    subgraph tecnicos["Módulos técnicos"]
        ratelimit["ratelimit<br/>RateLimiter, RateLimitPolicy"]
        exception["exception<br/>ApiException, ErrorType, GlobalExceptionHandler"]
        comum["comum<br/>CurrentUser, PageResponse,<br/>SearchTerms,<br/>PlainText, VisibleText, SafeText,<br/>Cursor, CursorPage"]
    end

    contas --> localidades
    contas --> ratelimit
    contas --> exception
    contas --> comum
    restaurantes --> contas
    restaurantes --> localidades
    restaurantes --> ratelimit
    restaurantes --> exception
    restaurantes --> comum
    visitas --> contas
    visitas --> restaurantes
    feed --> visitas
    feed --> contas
    feed --> restaurantes
    feed --> ratelimit
    feed --> comum
    visitas --> ratelimit
    visitas --> exception
    visitas --> comum
    localidades --> ratelimit
    localidades --> exception
    localidades --> comum
    comum --> exception
    ratelimit --> exception
    raiz --> exception
    raiz --> contas

    classDef previsto stroke-dasharray: 5 5
    class social,ranking,moderacao previsto
```

As setas mostram de quem cada módulo depende hoje. Os módulos tracejados ainda não existem: as dependências entre eles entram no diagrama quando forem criados, sempre sem ciclos (regras na seção 4 do `AGENTS.md`).

Pacotes transversais já existentes:

| Pacote | Conteúdo |
|---|---|
| `exception` | `GlobalExceptionHandler`, `ApiException`, `ErrorType` |
| `ratelimit` | `RateLimiter` e `RateLimitPolicy`: limite por usuário com Bucket4j em memória |
| `comum` | `CurrentUser`, `PageResponse`, `SearchTerms`, `PlainText`, `VisibleText`, `SafeText`, `Cursor` e `CursorPage`, usados por mais de um módulo |
| raiz | Classe da aplicação, `SecurityConfig`, `OpenApiConfig` (Swagger, só no perfil `dev`) e `RequestBodyLimitFilter` (corpo até 16 KB) |

## Contrato

O OpenAPI gerado pelo Spring é a fonte da verdade da API. O web gera tipos TypeScript a partir dele e o app KMP vai gerar um cliente do mesmo arquivo.

## Repositórios

Decidido em 06/12/2026 (ADR 0004), substituindo a proposta de monorepo do system design completo:

| Repositório | Conteúdo | Deploy |
|---|---|---|
| `tastebook` (este) | API Spring Boot na raiz, Maven, pacote `br.com.tastebook`, migrações Flyway | Render, imagem Docker (ADR 0005) |
| Repositório do front (a criar) | Web React (PWA) | Vercel |

Cada stack tem seu repositório, sua CI e seu ritmo de versão. O front consome o OpenAPI publicado por esta API.

## O que fica para depois

Realtime, cache (Redis), microsserviços, feed com fan-out, busca dedicada e Edge Functions só entram quando o gatilho descrito no system design completo aparecer.

## Pontos em aberto

- Como o OpenAPI chega ao repositório do front (artefato publicado na CI ou arquivo baixado da API em execução).
