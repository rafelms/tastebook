# Etapa B. Núcleo do MVP

- **Situação:** em andamento
- **Base no PRD:** RF-10, RF-11, RF-13, RF-14, RF-18 (só "Todos"), RF-19, RF-30 a RF-34, RF-36 a RF-39, RF-60 a RF-62, RF-64 (só "Registrar visita"), RF-65, RF-66 e RF-68; regras de negócio 1 a 5, 10 e 13
- **Repositórios:** API (`rafelms/tastebook`) e front (`rafelms/tastebook-web`)

## Objetivo

Uma pessoa publica uma visita e ela aparece no feed e na página do restaurante.

## Fora desta etapa

- Fotos (etapa D), mapa e ranking (etapa E), incluindo a posição no ranking da página do restaurante.
- Seguir, curtir, comentar, "Quero ir" e feed "Amigos" (etapa C).
- Editar e apagar visita (etapa C).

## Tarefas da API

Uma branch e um PR por tarefa, nesta ordem.

| # | Tarefa | Entrega |
|---|---|---|
| B1 | `refactor`: cidades saem de `contas` | Módulo de negócio `localidades` e módulo técnico `comum`, sem mudar nenhum endpoint |
| B2 | `feat(restaurantes)`: cadastro pela equipe | Criar, editar, ocultar e listar restaurantes (só `ADMIN`), lista de cozinhas, campo `admin` em `GET /api/me`, migração V9 |
| B3 | `feat(restaurantes)`: consulta | Busca por nome e bairro e página do restaurante com nota média e total de avaliações |
| B4 | `feat(visitas)`: nova visita | Restaurante, estrelas, pratos com nota e comentário; prato repetido soma ao existente |
| B5 | `feat(restaurantes)` e `feat(visitas)`: cardápio e "quem já foi" | Pratos com média e número de avaliações, avaliações de cada prato e visitas do restaurante |
| B6 | `feat(feed)`: feed "Todos" | Posts do mais recente para o mais antigo |

O contrato de cada endpoint (rota, corpo, respostas e erros) é definido na tarefa correspondente, antes da implementação.

## Módulos

| Módulo | Tipo | Conteúdo |
|---|---|---|
| `localidades` | negócio | Busca de cidades do IBGE e consulta de cidade por id para os outros módulos |
| `comum` | técnico | `CurrentUser`, `PageResponse`, `SearchTerms` e `VisibleText`, usados por mais de um módulo |

Mover só as cidades criaria dependência circular: `contas` usa cidades, e a busca de cidades usa o `CurrentUser`, que estava em `contas`.

## Paginação

| Lista | Tipo |
|---|---|
| Feed, "quem já foi", avaliações de um prato | Cursor |
| Busca de restaurantes, lista da equipe, cozinhas, cardápio | Páginas numeradas |

## Limites por usuário

| Ação | Limite |
|---|---|
| Publicar visita (RF-39) | 10 por hora |
| Buscar restaurante | 120 por minuto |
| Ler página do restaurante, cardápio, avaliações, "quem já foi" e feed | 120 por minuto |
| Escritas da equipe em restaurantes | 30 por minuto |

## Contrato da B2

| Método e rota | Quem | O que faz |
|---|---|---|
| `GET /api/cuisines` | logado | Lista os tipos de cozinha |
| `GET /api/admin/restaurants` | `ADMIN` | Lista e busca por nome e bairro (`q`) e por situação (`status`), incluindo os ocultos |
| `POST /api/admin/restaurants` | `ADMIN` | Cadastra |
| `PATCH /api/admin/restaurants/{id}` | `ADMIN` | Altera só os campos enviados; `status` oculta ou reativa |
| `/api/me` | logado | A resposta do próprio perfil ganha `admin`; o perfil público não muda |

- Restaurante com nome, endereço e cidade iguais a outro, sem diferenciar maiúsculas e acentos, é recusado com 409.
- Cidade ou cozinha inexistente dá 422; quem não é `ADMIN` recebe 403.
- A foto de capa fica para a etapa D.

## Contrato da B3 à B6

Todas as rotas exigem login.

| Tarefa | Método e rota | O que faz |
|---|---|---|
| B3 | `GET /api/restaurants` | Busca por nome e bairro |
| B3 | `GET /api/restaurants/{id}` | Página do restaurante, com nota média e total de avaliações |
| B4 | `POST /api/visits` | Publica a visita |
| B5 | `GET /api/restaurants/{id}/dishes` | Cardápio, da maior nota para a menor; com `q`, sugere os pratos que já existem enquanto a pessoa digita |
| B5 | `GET /api/dishes/{id}/ratings` | Avaliações de um prato |
| B5 | `GET /api/restaurants/{id}/visits` | "Quem já foi" |
| B6 | `GET /api/feed` | Feed "Todos", do mais recente para o mais antigo |

- Visita: estrelas de 1 a 5, obrigatórias; comentário de até 2.000 caracteres, e vazio vira "Visita registrada.".
- De 0 a 20 pratos por visita, nome de até 80 caracteres, sem repetir o mesmo prato; a nota é opcional.
- Na nova visita, a pessoa escolhe um prato que o restaurante já tem, pela sugestão, ou cadastra um novo. A lista de pratos não é fechada.
- O nome do prato é limpo antes de gravar: espaços especiais viram espaço comum e caracteres invisíveis são removidos, sem quebrar emojis.
- Notas de prato e médias em décimos inteiros em toda a API: 95 significa 9,5.
- Restaurante oculto não aparece na busca nem no feed, não abre a página e não recebe visita.
- Só publica quem já completou o perfil.

### Segurança dos dados enviados

Critério de aceite de cada tarefa, conferido pelo QA, além do `docs/padroes/seguranca.md`:

- comandos SQL, HTML e scripts enviados como texto são guardados ou buscados como texto, sem efeito;
- textos e listas acima do limite dão 400, e corpo acima de 16 KB dá 413;
- autor, datas, médias e contadores enviados no JSON não têm efeito;
- caracteres de controle e bidirecionais são recusados, a partir da B4, também nos campos e buscas que já existem.

## Entregas no front

Rotas e comportamento de cada tela são combinados entre o front e o humano. Já definido: tela de cadastro de restaurantes, visível só para `ADMIN` (B2). O front da etapa B é feito depois da B6, antes da etapa C.

## Critérios de pronto

- [ ] A equipe cadastra um restaurante com cidade da lista do IBGE; quem não é `ADMIN` recebe 403.
- [ ] Uma pessoa encontra o restaurante pela busca e publica uma visita com pratos e notas.
- [ ] A visita aparece no topo do feed "Todos" e em "quem já foi".
- [ ] O cardápio da galera mostra o prato com a média certa, sem duplicar nome repetido.
- [ ] CI verde nos dois repositórios.

## Decisões do humano

Decididas em 23/12/2026:

1. Módulos `localidades` e `comum`.
2. A cidade do restaurante aponta para `cities`, como no perfil, em vez de texto livre (migração V9).
3. Paginação e limites das tabelas acima.
4. Editar e apagar visita ficam para a etapa C.
5. Sem eventos nem execução assíncrona nesta etapa.
6. Contrato da B2, com a regra de restaurante repetido, a lista da equipe, a tela de cadastro no site e o campo `admin`.
7. A V9 troca `city` e `state` por `city_id` de uma vez, sem a etapa intermediária de "primeiro adiciona, depois remove", porque nenhuma versão publicada da API usa a tabela `restaurants`.
8. Contrato e regras da B3 à B6, com a segurança dos dados enviados como critério de aceite.
9. O backend da etapa B é terminado antes do front dela.
