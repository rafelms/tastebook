# Modelo de dados

Versão completa, diagrama ER e medições: [Tastebook: modelagem inicial do banco](https://claude.ai/artifact/3J8uiFAtHiERyp26vCV9Vv) (06/12/2026).

## Resumo

13 tabelas de domínio e 1 de apoio. Médias, contadores e ranking são calculados na leitura, com índices, sem colunas de contador nem cache.

| Tabela | Entidade do PRD | Pontos principais |
|---|---|---|
| `profiles` | Pessoa | `id` = `auth.users.id` (cascade); `username` único `^[a-z0-9_.]{3,30}$`; `city_id` opcional aponta para `cities`; e-mail fica só no Auth |
| `cities` | Cidade | Os 5.571 municípios do IBGE: `id` é o código IBGE, `name`, `state` (UF). Só leitura, carregada pela V8 |
| `user_roles` | (papel da equipe) | `role` só `ADMIN`; separada de `profiles` para o perfil ter só dados públicos (ADR 0004) |
| `follows` | Seguir | PK composta; não seguir a si mesmo |
| `blocks` | Bloqueio | PK composta; não bloquear a si mesmo |
| `cuisines` | Tipo de comida | 8 tipos do passaporte já inseridos |
| `restaurants` | Restaurante | `city` padrão Palmas, `state` padrão TO; `map_provider` e `provider_place_id` prontos para o Google Maps; status `active` ou `hidden` |
| `dishes` | Prato | `name_key` gerada pelo banco: "Lámen" e "lamen" são o mesmo prato |
| `visits` | Visita | `stars` de 1 a 5 |
| `dish_ratings` | Avaliação de prato | `score` de 0 a 100 em décimos ou nulo |
| `photos` | Foto | `dish` exige prato, `ambient` proíbe |
| `likes` | Curtida | uma por pessoa e visita |
| `comments` | Comentário | 1 a 1.000 caracteres |
| `want_to_go` | Quero ir | PK composta |
| `reports` | Denúncia | uma por pessoa e alvo |

Views de leitura: `dish_stats` e `restaurant_stats`.

## Regras que valem para o código

- Paginação por cursor (`created_at`, `id`) no feed e em listas que crescem sem limite; nunca `offset` nessas listas.
- Detalhes de vários itens em lote (`where visit_id = any(:ids)`), nunca uma consulta por item.
- Filtrar as views pela coluna da própria view, para o índice ser usado.
- O "encontra ou cria" do prato é um `insert ... on conflict (restaurant_id, name_key) do update ... returning id`.
- Nota do prato em décimos inteiros: 95 vira "9,5" só na tela.

## Migrações

As migrações ficam em `src/main/resources/db/migration` e rodam pelo Flyway quando a aplicação sobe.

| Arquivo | O que cria |
|---|---|
| `V1__extensoes_e_funcoes.sql` | `pg_trgm`, `unaccent` no schema `extensions`, função `normaliza()` e gatilho de `updated_at` |
| `V2__perfis_e_social.sql` | `profiles`, `follows`, `blocks`, `user_roles` |
| `V3__restaurantes_e_pratos.sql` | `cuisines` com os 8 tipos, `restaurants`, `dishes`, `want_to_go` |
| `V4__visitas.sql` | `visits`, `dish_ratings`, `photos`, `likes`, `comments` |
| `V5__moderacao.sql` | `reports` |
| `V6__views_de_leitura.sql` | views `dish_stats` e `restaurant_stats` |
| `V7__acesso_supabase.sql` | RLS ligado sem políticas em todas as tabelas e permissões retiradas de `anon` e `authenticated` |
| `V8__cidades_ibge.sql` | `cities` com os municípios do IBGE (gerada a partir de um CSV do IBGE), troca `profiles.city` (texto) por `profiles.city_id`, RLS e permissões como na V7 |
| `db/local/V0__stub_auth.sql` | Só nos perfis `dev` e `test`: cria um `auth.users` mínimo, porque o Postgres puro não tem o schema `auth` do Supabase |

- O perfil `prod` usa só `db/migration`; `dev` e `test` usam também `db/local`.
- Migração aplicada não se edita: qualquer mudança é uma migração nova (`V8__...`).
- As migrações sempre aceitam a versão anterior da API (primeiro adiciona, depois remove).
- O teste `integration/database/MigrationsIntegrationTest` aplica tudo num Postgres 17 e confere as regras principais: prato com nome repetido, seguir a si mesmo, formato do `username`, papéis válidos, faixa da nota, médias das views, RLS ligado e exclusão em cascata a partir de `auth.users`.

Versão do banco: o projeto Supabase roda PostgreSQL 17.12 (conferido em 06/12/2026). Testes e `compose.yaml` usam `postgres:17-alpine`.

Diferenças em relação à proposta original da modelagem: entrou a tabela `user_roles` (ADR 0004) e os comentários dos arquivos SQL foram retirados, seguindo a regra de código sem comentários; as explicações estão neste documento e no documento completo da modelagem.
