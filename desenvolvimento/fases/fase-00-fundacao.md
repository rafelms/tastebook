# Fase 0. Fundação do repositório

## Objetivo

Deixar o repositório pronto para o desenvolvimento das funcionalidades: build e testes verdes, regras de trabalho documentadas, padrões de código definidos e esteira de CI com segurança.

## Entregas

| Entrega | Situação |
|---|---|
| Projeto Spring Boot compilando e testes passando com Testcontainers | Feito |
| OAuth2 Resource Server validando JWT do Supabase sem quebrar sem chave | Feito |
| Perfis `dev` e `prod`, `logback-spring.xml` | Feito |
| `GlobalExceptionHandler` com `ApiException` e `ErrorType` | Feito |
| `AGENTS.md`, `CLAUDE.md`, `docs/` e `desenvolvimento/` | Feito, aguardando revisão |
| Workflows de CI e segurança e Dependabot (arquivos) | Feito, aguardando revisão |
| Primeiro commit e push | Feito em 06/12/2026 |
| Proteções no GitHub (ruleset, limite de interação, secret scanning) | Feito em 06/12/2026 |
| Migrações Flyway V1 a V7 no repositório, com `user_roles` | Feito no branch `feat/migracoes-iniciais`, aguardando PR |
| Migrações aplicadas no Supabase | Aguardando autorização |

## Critério de pronto

- `mvnw verify` verde na máquina e na CI.
- `main` protegida, só recebendo código por PR com a CI verde.
- Migrações aplicadas a um Postgres de teste pela suíte de testes.

## Perguntas

| # | Pergunta | Situação |
|---|---|---|
| 1 | Monorepo ou API na raiz? | Decidido em 06/12/2026: API na raiz com Maven, front em outro repositório (ADR 0004) |
| 2 | De onde vem o papel `ADMIN`? | Decidido em 06/12/2026: tabela no nosso banco (ADR 0004) |
| 3 | Tipo de paginação | Decidido em 06/12/2026: cursor ou páginas numeradas conforme a finalidade do endpoint (ADR 0004) |
| 4 | Versão do Postgres do Supabase | Definido em 06/12/2026: PostgreSQL 17.12; testes e compose usam `postgres:17-alpine` |
| 5 | Pacote base | Decidido em 06/12/2026: `br.com.tastebook`, já aplicado (ADR 0004) |

## Configuração do projeto Supabase

Na criação:

| Campo | Valor |
|---|---|
| Região | São Paulo (sa-east-1), em "Need a specific region?" |
| Data API | Desligada: a API Spring é a única porta de dados |
| Grant API access to new tables | Desligado |
| RLS automático em tabelas novas | Ligado |

Depois de criado:

1. Anotar a versão do Postgres em Settings > Infrastructure.
2. Authentication > Sign In / Providers: e-mail ligado; Google ligado depois de criar o OAuth Client no Google Cloud.
3. Authentication > URL Configuration: Site URL e Redirect URLs do front local (`http://localhost:5173`); domínio da Vercel quando existir.
4. Settings > JWT Keys: confirmar chaves de assinatura assimétricas (a API valida pelo JWKS).
5. Storage: bucket privado `photos`.
6. Guardar URL do projeto, senha do banco e connection string (Session pooler) num gerenciador de senhas, nunca no repositório nem em chat.
