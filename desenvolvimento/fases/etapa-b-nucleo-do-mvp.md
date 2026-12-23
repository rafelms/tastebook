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
| B2 | `feat(restaurantes)`: cadastro pela equipe | Criar, editar e ocultar restaurante (só `ADMIN`), lista de cozinhas, migração V9 |
| B3 | `feat(restaurantes)`: consulta | Busca por nome e bairro e página do restaurante com nota média e total de avaliações |
| B4 | `feat(visitas)`: nova visita | Restaurante, estrelas, pratos com nota e comentário; prato repetido soma ao existente |
| B5 | `feat(restaurantes)` e `feat(visitas)`: cardápio e "quem já foi" | Pratos com média e número de avaliações, avaliações de cada prato e visitas do restaurante |
| B6 | `feat(feed)`: feed "Todos" | Posts do mais recente para o mais antigo |

O contrato de cada endpoint (rota, corpo, respostas e erros) é definido na tarefa correspondente, antes da implementação.

## Módulos

| Módulo | Tipo | Conteúdo |
|---|---|---|
| `localidades` | negócio | Busca de cidades do IBGE e consulta de cidade por id para os outros módulos |
| `comum` | técnico | `CurrentUser`, `PageResponse` e `SearchTerms`, usados por mais de um módulo |

Mover só as cidades criaria dependência circular: `contas` usa cidades, e a busca de cidades usa o `CurrentUser`, que estava em `contas`.

## Paginação

| Lista | Tipo |
|---|---|
| Feed, "quem já foi", avaliações de um prato | Cursor |
| Busca de restaurantes, cardápio | Páginas numeradas |

## Limites por usuário

| Ação | Limite |
|---|---|
| Publicar visita (RF-39) | 10 por hora |
| Buscar restaurante | 120 por minuto |
| Escritas da equipe em restaurantes | 30 por minuto |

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
