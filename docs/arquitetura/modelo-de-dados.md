# Modelo de dados

Versão completa, diagrama ER e medições: [Tastebook: modelagem inicial do banco](https://claude.ai/artifact/3J8uiFAtHiERyp26vCV9Vv) (06/12/2026).

## Resumo

12 tabelas de domínio e 1 de apoio. Médias, contadores e ranking são calculados na leitura, com índices, sem colunas de contador nem cache.

| Tabela | Entidade do PRD | Pontos principais |
|---|---|---|
| `profiles` | Pessoa | `id` = `auth.users.id` (cascade); `username` único `^[a-z0-9_.]{3,30}$`; e-mail fica só no Auth |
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

As migrações propostas (V1 a V7, mais `V0__stub_auth.sql` só para testes) estão nos arquivos do projeto no Claude, na pasta `banco/`, junto com `consultas-mvp.sql`. **Ainda não foram aplicadas a este repositório.** Copiar para `src/main/resources/db/migration` depende de autorização do humano.

Versão do banco: o projeto Supabase roda PostgreSQL 17.12 (conferido em 06/12/2026). Testes e `compose.yaml` usam `postgres:17-alpine`, a mesma versão principal. As migrações foram escritas e testadas em Postgres 16; ao trazê-las para o repositório, a suíte de testes as valida no 17.
