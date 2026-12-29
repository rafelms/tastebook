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
| `cuisines` | Tipo de comida | 17 tipos: 8 do passaporte e 9 fora dele (`in_passport = false`, V10); "Outros" é sempre o último na lista |
| `restaurant_candidates` | Candidato a restaurante | Local importado de dados abertos, à espera de validação; `status` `pending`, `approved` ou `discarded`; único por origem e id na origem; `restaurant_id` único, preenchido só quando aprovado (V11 e V12); CEP opcional (V12) |
| `restaurants` | Restaurante | CEP com 8 dígitos, opcional no banco e obrigatório no cadastro manual (V12); `city_id` obrigatório aponta para `cities`; nome, endereço (até 200) e bairro (até 80) obrigatórios; nome, endereço e cidade não se repetem; `map_provider` e `provider_place_id` prontos para o Google Maps; status `active` ou `hidden` |
| `dishes` | Prato | `name_key` gerada pelo banco: "Lámen" e "lamen" são o mesmo prato |
| `visits` | Visita | `stars` de 1 a 5 |
| `dish_ratings` | Avaliação de prato | `score` de 0 a 100 em décimos ou nulo |
| `photos` | Foto | `dish` exige prato, `ambient` proíbe |
| `likes` | Curtida | uma por pessoa e visita |
| `comments` | Comentário | 1 a 1.000 caracteres |
| `want_to_go` | Quero ir | PK composta |
| `reports` | Denúncia | uma por pessoa e alvo |

Views de leitura: `dish_stats` e `restaurant_stats`.

## Diagrama ER

Estado depois da V12. `auth.users` pertence ao Supabase Auth; as outras tabelas estão no schema `public`. `reports.target_id` aponta para uma visita, um comentário ou um perfil conforme `target_type`, sem chave estrangeira.

```mermaid
erDiagram
    AUTH_USERS ||--|| PROFILES : "id"
    CITIES |o--o{ PROFILES : "city_id"
    PROFILES ||--o{ USER_ROLES : "profile_id"
    PROFILES ||--o{ FOLLOWS : "follower_id / followee_id"
    PROFILES ||--o{ BLOCKS : "blocker_id / blocked_id"
    CUISINES ||--o{ RESTAURANTS : "cuisine_id"
    CITIES ||--o{ RESTAURANTS : "city_id"
    CITIES ||--o{ RESTAURANT_CANDIDATES : "city_id"
    CUISINES ||--o{ RESTAURANT_CANDIDATES : "cuisine_id"
    RESTAURANTS |o--o| RESTAURANT_CANDIDATES : "restaurant_id"
    RESTAURANTS ||--o{ DISHES : "restaurant_id"
    PROFILES |o--o{ DISHES : "added_by"
    PROFILES ||--o{ WANT_TO_GO : "profile_id"
    RESTAURANTS ||--o{ WANT_TO_GO : "restaurant_id"
    PROFILES ||--o{ VISITS : "author_id"
    RESTAURANTS ||--o{ VISITS : "restaurant_id"
    VISITS ||--o{ DISH_RATINGS : "visit_id"
    DISHES ||--o{ DISH_RATINGS : "dish_id"
    VISITS ||--o{ PHOTOS : "visit_id"
    RESTAURANTS ||--o{ PHOTOS : "restaurant_id"
    DISHES |o--o{ PHOTOS : "dish_id"
    PHOTOS |o--o| DISHES : "cover_photo_id"
    VISITS ||--o{ LIKES : "visit_id"
    PROFILES ||--o{ LIKES : "profile_id"
    VISITS ||--o{ COMMENTS : "visit_id"
    PROFILES ||--o{ COMMENTS : "author_id"
    PROFILES |o--o{ REPORTS : "reporter_id"

    AUTH_USERS {
        uuid id PK
    }
    PROFILES {
        uuid id PK, FK
        text username UK
        text display_name
        text avatar_path
        smallint avatar_color
        integer city_id FK
        timestamptz created_at
        timestamptz updated_at
    }
    CITIES {
        integer id PK "código IBGE"
        text name
        char state
    }
    USER_ROLES {
        uuid profile_id PK, FK
        text role PK "ADMIN"
        timestamptz granted_at
    }
    FOLLOWS {
        uuid follower_id PK, FK
        uuid followee_id PK, FK
        timestamptz created_at
    }
    BLOCKS {
        uuid blocker_id PK, FK
        uuid blocked_id PK, FK
        timestamptz created_at
    }
    RESTAURANT_CANDIDATES {
        uuid id PK
        text source
        text source_id
        text name
        text address
        text neighborhood
        text postal_code
        integer city_id FK
        uuid restaurant_id FK
        smallint cuisine_id FK
        float lat
        float lng
        numeric confidence
        text status
        timestamptz created_at
        timestamptz updated_at
    }
    CUISINES {
        smallint id PK
        text slug UK
        text name UK
        boolean in_passport
    }
    RESTAURANTS {
        uuid id PK
        text name
        text address
        text neighborhood
        text postal_code
        integer city_id FK
        float lat
        float lng
        smallint cuisine_id FK
        text cover_photo_path
        text map_provider
        text provider_place_id
        restaurant_status status
        timestamptz created_at
        timestamptz updated_at
    }
    DISHES {
        uuid id PK
        uuid restaurant_id FK
        text name
        text name_key "gerada"
        uuid added_by FK
        uuid cover_photo_id FK
        timestamptz created_at
    }
    WANT_TO_GO {
        uuid profile_id PK, FK
        uuid restaurant_id PK, FK
        timestamptz created_at
    }
    VISITS {
        uuid id PK
        uuid author_id FK
        uuid restaurant_id FK
        smallint stars "1 a 5"
        text comment
        timestamptz created_at
        timestamptz updated_at
    }
    DISH_RATINGS {
        uuid id PK
        uuid visit_id FK
        uuid dish_id FK
        smallint score "0 a 100"
        smallint position
        timestamptz created_at
    }
    PHOTOS {
        uuid id PK
        uuid visit_id FK
        uuid restaurant_id FK
        uuid dish_id FK
        photo_kind kind
        text storage_path UK
        integer width
        integer height
        smallint position
        timestamptz created_at
    }
    LIKES {
        uuid visit_id PK, FK
        uuid profile_id PK, FK
        timestamptz created_at
    }
    COMMENTS {
        uuid id PK
        uuid visit_id FK
        uuid author_id FK
        text body
        timestamptz created_at
    }
    REPORTS {
        uuid id PK
        uuid reporter_id FK
        report_target target_type
        uuid target_id
        text reason
        text details
        report_status status
        timestamptz created_at
        timestamptz resolved_at
    }
```

## Regras que valem para o código

- Paginação por cursor (`created_at`, `id`) no feed e em listas que crescem sem limite; nunca `offset` nessas listas.
- Detalhes de vários itens em lote (`where visit_id = any(:ids)`), nunca uma consulta por item.
- A consulta por cursor usa `created_at <= :c and (created_at < :c or id < :id)`, para o índice por `created_at` ser usado.
- Um módulo não lê a tabela de outro por SQL. A única exceção é a consulta do feed (ver "Pontos críticos para mudanças"); qualquer outra precisa de aprovação do humano.
- Filtrar as views pela coluna da própria view, para o índice ser usado.
- O "encontra ou cria" do prato é um `insert ... on conflict (restaurant_id, name_key) do update ... returning id`, um só para todos os pratos da visita, na ordem de `name_key`, para visitas simultâneas não travarem uma à outra. O prato que já existe mantém o nome e o `added_by`. Antes disso, a API limpa o nome: separadores de espaço Unicode viram um espaço comum, espaços seguidos viram um só, as pontas saem e os caracteres invisíveis de formatação previstos e os seletores de variação são removidos, menos os que fazem parte de um emoji. O `q` do cardápio do restaurante passa pela mesma limpeza.
- Restaurante repetido é o de mesmo nome, endereço e cidade, comparados por `normaliza()` (sem diferenciar maiúsculas, acentos e espaços repetidos). O service verifica antes de gravar e o índice único `restaurants_nome_endereco_cidade_uq` cobre gravações simultâneas; nos dois casos a resposta é 409.
- Nota do prato em décimos inteiros: 95 vira "9,5" só na tela.

## Pontos críticos para mudanças

Consulte esta seção ao planejar qualquer mudança nas tabelas ou nos módulos citados.

### Consulta do feed lê a situação do restaurante

- **Onde:** `VisitRepository.findVisibleBefore`, no módulo `visitas`, usada por `GET /api/feed`.
- **O que faz:** lê `restaurants.status` direto por SQL, num `exists`, e só traz visitas de restaurante com `status = 'active'`.
- **Por que existe:** filtrar depois da consulta deixaria páginas incompletas ou vazias no meio do feed. Exceção à separação dos módulos aprovada pelo humano em 23/12/2026.
- **Por que é crítica:** o `ModularityTest` e o compilador não enxergam SQL. Uma mudança em `restaurantes` pode quebrar o feed, ou mudar o que ele mostra, sem que o build do módulo acuse.
- **Rever a consulta antes de:**
  - renomear, mover ou trocar o tipo de `restaurants.status` ou `restaurants.id`;
  - criar uma situação nova, como "fechado": com o filtro atual, as visitas desse restaurante sumiriam do feed;
  - mudar o significado de `active` ou `hidden`;
  - separar `restaurantes` em outro banco ou serviço;
  - mudar a ordem ou a paginação do feed.
- **Ajustar junto:** `RestaurantCatalog.findAllActive`, que monta os restaurantes de cada página com o mesmo critério. Se os dois divergirem, a página volta a vir incompleta.
- **Como conferir:** `FeedIntegrationTest`, no caso `hiddenRestaurantsNeverShortenAPageAndComeBackWhenReactivated`, e o plano de execução com volume.

## Mudanças previstas (etapas B a F)

Levantadas em 29/12/2026, comparando as decisões com o esquema atual. Cada uma vira migração na tarefa correspondente, com o contrato aprovado pelo humano.

| Etapa | O que o esquema atual não cobre |
|---|---|
| B | Resolvido na B9: `restaurants.neighborhood` continua obrigatório, e a aprovação de candidato exige bairro. `map_provider` continua só com `mapbox` e `google`, sem mudança: a origem do candidato fica em `restaurant_candidates` e o vínculo é `restaurant_candidates.restaurant_id` |
| C | `visits` e `comments` não têm situação para a equipe ocultar o conteúdo denunciado |
| D | `profiles` não tem caminho da foto de capa; `photos` não tem situação de ocultada nem caminho da miniatura; `report_target` não inclui foto |
| F | Registros de acesso com prazo de 6 meses (ADR 0009) |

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
| `V9__restaurantes_cidade_e_regras.sql` | Troca `restaurants.city` e `state` por `city_id` (converte as linhas existentes pelo nome e UF e falha se alguma não casar), limita o tamanho de `address` e `neighborhood` e cria o índice único de restaurante repetido |
| `V10__tipos_de_comida.sql` | Insere 9 tipos de comida fora do passaporte (`in_passport = false`): Hambúrguer, Pizza, Churrasco, Frutos do mar, Café, Bar, Doces e sorvetes, Lanches e Outros. Não altera os 8 tipos existentes |
| `V11__candidatos_de_restaurantes.sql` | Cria `restaurant_candidates` (origem `overture`, único por origem e id na origem, `status` `pending`, `approved` ou `discarded`), com checks de tamanho e faixa, `updated_at`, RLS ligado e permissões retiradas de `anon` e `authenticated` |
| `V12__cep_e_validacao_de_candidatos.sql` | `postal_code` (8 dígitos, não `77000000`, nulo permitido) em `restaurants` e em `restaurant_candidates`; `restaurant_candidates.restaurant_id` com unicidade e FK para `restaurants`; check de que só candidato aprovado tem restaurante; índice de `city_id` com o nome normalizado para os avisos. Nenhum dado existente é alterado |
| `db/local/V0__stub_auth.sql` | Só nos perfis `dev` e `test`: cria um `auth.users` mínimo, porque o Postgres puro não tem o schema `auth` do Supabase |

- O perfil `prod` usa só `db/migration`; `dev` e `test` usam também `db/local`.
- Migração aplicada não se edita: qualquer mudança é uma migração nova (`V10__...`).
- As migrações sempre aceitam a versão anterior da API (primeiro adiciona, depois remove).
- O teste `integration/database/MigrationsIntegrationTest` aplica tudo num Postgres 17 e confere as regras principais: prato com nome repetido, seguir a si mesmo, formato do `username`, papéis válidos, faixa da nota, médias das views, RLS ligado e exclusão em cascata a partir de `auth.users`.

Versão do banco: o projeto Supabase roda PostgreSQL 17.12 (conferido em 06/12/2026). Testes e `compose.yaml` usam `postgres:17-alpine`.

Diferenças em relação à proposta original da modelagem: entrou a tabela `user_roles` (ADR 0004) e os comentários dos arquivos SQL foram retirados, seguindo a regra de código sem comentários; as explicações estão neste documento e no documento completo da modelagem.
