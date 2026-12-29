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
| B7 | `feat(restaurantes)`: novos tipos de comida | Hambúrguer, Pizza, Churrasco, Frutos do mar, Café, Bar, Doces e sorvetes, Lanches e Outros, fora do passaporte |
| B8 | `feat(restaurantes)`: importação do Overture | Candidatos de Palmas com confiança de 0,7 ou mais, sem aparecer no app |
| B9 | `feat(restaurantes)`: validação em lote | A equipe corrige bairro e tipo, aprova ou descarta vários de uma vez |
| B10 | `feat(restaurantes)`: "Abrir no Google Maps" | O que a página do restaurante precisa para montar o link |

B1 a B6 estão mescladas (PRs #20 a #26), e o front delas está publicado. B7 a B10 foram acrescentadas em 29/12/2026 ([ADR 0006](../../docs/decisoes/0006-importacao-de-restaurantes.md) e [ADR 0008](../../docs/decisoes/0008-mapa-aberto.md)) e seguem o ritmo novo: API mesclada, depois o front, uma por vez. A B7 está implementada; o front não tem o que implementar. A B8 e a B9 saem juntas no front, numa tela só.

O contrato de cada endpoint (rota, corpo, respostas e erros) é definido na tarefa correspondente, antes da implementação.

### A definir no contrato da B10

- **B10:** a resposta de `GET /api/restaurants/{id}` pode já bastar para o link. Nesse caso a tarefa é só do front.

## Contrato da B8

Importação de candidatos do Overture Maps, pelo script em [ferramentas/importacao](../../ferramentas/importacao/README.md), fora da API. A API só recebe o lote e grava candidatos, que não aparecem no app (ADR 0006).

| Método e rota | Quem | O que faz |
|---|---|---|
| `POST /api/admin/restaurant-candidates` | `ADMIN` | Recebe um lote de 1 a 25 candidatos e devolve `200` com `received`, `created` e `ignored` |

- Cada candidato tem `source` (só `overture`), `sourceId`, `name`, `cityId`, `cuisineId`, `lat`, `lng` e `confidence` (de 0 a 1) obrigatórios; `address` e `neighborhood` opcionais, com o mesmo limite e as mesmas regras de texto do cadastro da equipe.
- Candidato já existente é ignorado em qualquer situação (pendente, aprovado ou descartado), sem alterar a linha. Vale também para item repetido no mesmo lote e para envios simultâneos, que não dão erro.
- Erro em qualquer item (validação, cidade ou tipo inexistente) recusa o lote inteiro e não grava nada. Respostas: 400 validação, 403 sem `ADMIN`, 413 corpo acima de 16 KB, 422 cidade ou tipo inexistente, 429 limite de 30 escritas por minuto.
- Situação de cada candidato: `pending`, `approved` ou `discarded`; começa `pending`. Listar, corrigir, aprovar e descartar são da B9.
- Sem execução assíncrona.
- A tabela `restaurant_candidates` (V11) é separada de `restaurants`, que não muda nesta tarefa.

### Filtro do script

- Locais de comida e bebida (`food_and_drink` ou `restaurant` na taxonomia), com confiança de 0,7 ou mais, dentro do retângulo de Palmas.
- Só o município de Palmas: localidade vazia ou "Plano Diretor Sul", ou "Palmas", com região TO, BR-TO ou vazia.
- Fica de fora qualquer local que declare outro município, e qualquer local cujo endereço cite Luzimangues, mesmo que declare Palmas. Luzimangues é distrito de Porto Nacional.
- Locais sem taxonomia não entram.

### Bairro sugerido

- Quadra com Sul no endereço → "Plano Diretor Sul"; com Norte → "Plano Diretor Norte". Siglas antigas: ARSE, ARSO, ACSE, ACSO e ASR SE são Sul; ARNE, ARNO, ACNE, ACNO e ASR NE são Norte. ACSU e ACSV seguidas de SE ou SO são Sul, e seguidas de NE ou NO são Norte; sozinhas não indicam nada.
- Taquaralto, Aureny e Taquaruçu entram com o próprio nome. Graciosa, sozinha ou como "Praia da Graciosa", vira "Praia da Graciosa".
- Nome de bairro logo depois de avenida, av, rua ou "saída pra/para" não conta.
- "Plano Diretor Sul" ou "Plano Diretor Norte" escrito por extenso vale como sugestão quando nada mais foi reconhecido.
- Sem nada reconhecível, ou com dois bairros diferentes no mesmo endereço (Sul e Norte, ou Sul e um nome, por exemplo), o bairro fica vazio. Nada é deduzido por coordenada, nome de shopping ou avenida.
- O endereço não é reescrito.

### Tabela de conversão

É a mesma de `CATEGORIA_PARA_TIPO` em `ferramentas/importacao/candidatos.py`. As categorias são as da taxonomia principal do Overture (release 2026-12-16.0).

| id | Tipo | Categorias do Overture que viram esse tipo |
|---|---|---|
| 1 | Japonesa | `japanese_restaurant`, `sushi_restaurant` |
| 2 | Italiana | `italian_restaurant` |
| 3 | Nordestina | nenhuma; a equipe escolhe na validação |
| 4 | Mexicana | `mexican_restaurant`, `taco_restaurant` |
| 5 | Árabe | `middle_eastern_restaurant`, `arabian_restaurant`, `doner_kebab_restaurant` |
| 6 | Vegana | `vegetarian_restaurant`, `vegan_restaurant` |
| 7 | Brasileira | `brazilian_restaurant` |
| 8 | Chinesa | `chinese_restaurant` |
| 9 | Hambúrguer | `burger_restaurant` |
| 10 | Pizza | `pizza_restaurant` |
| 11 | Churrasco | `barbecue_restaurant`, `steakhouse` |
| 12 | Frutos do mar | `seafood_restaurant` |
| 13 | Café | `coffee_shop`, `cafe`, `cafeteria`, `tea_room`, `bakery` |
| 14 | Bar | `bar`, `beer_bar`, `cocktail_bar`, `dive_bar`, `pub`, `lounge`, `brewery`, `beer_garden`, `gastropub` |
| 15 | Doces e sorvetes | `ice_cream_shop`, `gelato_shop`, `dessert_shop`, `donut_shop`, `chocolatier`, `candy_store` |
| 16 | Lanches | `fast_food_restaurant`, `food_truck_stand`, `hot_dog_restaurant`, `sandwich_shop`, `diner`, `smoothie_juice_bar` |
| 17 | Outros | tudo que não casar acima, como `restaurant`, `food_and_drink`, `buffet_restaurant` e `bar_and_grill_restaurant` |

### Licenças

As fontes e as licenças estão na [ADR 0006](../../docs/decisoes/0006-importacao-de-restaurantes.md). A página "Fontes dos dados" do site é do front e precisa estar no ar antes da primeira aprovação de candidato, na B9.

## Contrato da B9

Validação dos candidatos pela equipe e CEP obrigatório no cadastro manual (decisão do humano, 29/12/2026). A B8 está mesclada (PR #31) e em produção.

### CEP

- Campo `postalCode`: 8 dígitos, com ou sem hífen. Guarda e devolve com 8 dígitos; só confere o formato, sem serviço externo. `77000000` e `77000-000` são recusados na API.
- Cadastro manual: obrigatório; sem CEP dá 400.
- Edição manual: se o restaurante não tem CEP e a requisição não envia o campo, recusa com 422 quando a requisição muda algum dado além do `status`. Mudar só o `status` (ocultar ou reativar) segue funcionando sem CEP.
- Importação: opcional; `77000-000` conta como vazio, sem derrubar o lote.
- Respostas da equipe e a página do restaurante devolvem o CEP, que pode ser nulo.
- Pendência: entre a publicação da API e a do front, a tela atual não envia CEP. Por isso o cadastro manual dá erro, e a edição de quem está sem CEP também.
- Intenção do humano: recriar o banco de produção no futuro, quando o CEP poderá virar obrigatório também no banco. Hoje a V12 não exige, porque há restaurantes sem CEP.

### Rotas (só `ADMIN`)

| Método e rota | O que faz |
|---|---|
| `GET /api/admin/restaurant-candidates` | Paginada. Busca `q` por nome, endereço e bairro; `status` (padrão `pending`); `cuisineId`; `missingNeighborhood` e `missingPostalCode`. Cada item traz `warnings` |
| `PATCH /api/admin/restaurant-candidates/{id}` | Corrige nome, endereço, bairro, CEP, tipo, cidade, latitude e longitude de um pendente. 404 se não existe; 409 se não está pendente |
| `PATCH /api/admin/restaurant-candidates` | Aplica bairro e/ou tipo a vários pendentes. CEP, cidade, latitude e longitude não entram no lote |
| `POST /api/admin/restaurant-candidates/approve` | Aprova e cria o restaurante ativo |
| `POST /api/admin/restaurant-candidates/discard` | Descarta pendente |
| `POST /api/admin/restaurant-candidates/restore` | Devolve descartado para pendente |

- Limites: leitura com `RESTAURANT_SEARCH` (120 por minuto); escrita com `RESTAURANT_WRITE` (30 por minuto). Cada requisição de lote conta uma vez.
- Lote de 1 a 50 ids; ids repetidos contam uma vez; lista vazia ou acima de 50 dá 400.
- Cada item é independente, numa transação própria. A resposta é `{done, failures}`, e cada falha traz `id` e `reason`.
- Motivos: `not_found` (não existe); `invalid_status` (não está na situação que a ação exige); `missing_data` (com `missingFields`: `address`, `neighborhood` ou `postalCode`); `duplicate` (repetido); `internal_error` (erro de acesso a dados do item, registrado em log com o id; a resposta não traz detalhe do banco; só esse item é desfeito e os outros seguem).
- Aprovar exige endereço, bairro, CEP e tipo.
- Repetido na aprovação é só o que tem o mesmo nome, endereço e cidade de restaurante existente, ou de outro candidato aprovado antes no mesmo lote. Mesmo nome sozinho só avisa.
- Descartar só vale para pendente. Restaurar só vale para descartado.
- Corrida: a linha do candidato é bloqueada na ação. Aprovações simultâneas do mesmo candidato, ou de dois iguais, criam um restaurante só e não dão erro 500.
- Avisos (`warnings`): `same_name_in_city` (restaurante com o mesmo nome na cidade), `same_name_and_address_in_city` (mesmo nome e endereço na cidade) e `same_name_candidate` (outro candidato pendente com o mesmo nome na cidade). Restaurante gerado pelo próprio candidato não conta.
- Sem execução assíncrona.

## Módulos

| Módulo | Tipo | Conteúdo |
|---|---|---|
| `localidades` | negócio | Busca de cidades do IBGE e consulta de cidade por id para os outros módulos |
| `comum` | técnico | `CurrentUser`, paginação, termos de busca e regras de texto, usados por mais de um módulo |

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

## Contrato da B7

| id | slug | Nome | O que cobre |
|---|---|---|---|
| 9 | `hamburguer` | Hambúrguer | Hamburguerias |
| 10 | `pizza` | Pizza | Pizzarias |
| 11 | `churrasco` | Churrasco | Churrascarias e carnes |
| 12 | `frutos-do-mar` | Frutos do mar | Peixes |
| 13 | `cafe` | Café | Padarias e casas de chá |
| 14 | `bar` | Bar | Cervejarias e gastrobares |
| 15 | `doces-e-sorvetes` | Doces e sorvetes | Sorveterias, confeitarias e chocolaterias |
| 16 | `lanches` | Lanches | Fast food, food truck, cachorro-quente e sucos |
| 17 | `outros` | Outros | O que não tiver tipo claro |

- Os 8 tipos do passaporte não mudam; os 9 acima ficam fora do passaporte.
- `GET /api/cuisines`: mesma rota e mesmos campos, paginado. Ordem alfabética sem diferenciar acentos, com "Outros" sempre por último.
- Cadastro e edição de restaurante aceitam os 17 tipos; tipo inexistente dá 422.
- A tabela que converte as categorias do Overture nos nossos tipos fica na B8.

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

Rotas e comportamento de cada tela são combinados entre o front e o humano. Já definido: tela de cadastro de restaurantes, visível só para `ADMIN` (B2). O front da B1 à B6 foi feito depois da B6. O da B7 não tem o que implementar. O da B8 sai junto com o da B9, numa tela só, antes da etapa C.

## Critérios de pronto

- [ ] A equipe cadastra um restaurante com cidade da lista do IBGE; quem não é `ADMIN` recebe 403.
- [ ] Uma pessoa encontra o restaurante pela busca e publica uma visita com pratos e notas.
- [ ] A visita aparece no topo do feed "Todos" e em "quem já foi".
- [ ] O cardápio da galera mostra o prato com a média certa, sem duplicar nome repetido.
- [ ] Os locais importados de Palmas só aparecem na busca depois de aprovados no painel, e o descartado não volta ao importar de novo.
- [ ] A página do restaurante abre o local certo no Google Maps.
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
9. O backend da etapa B é terminado antes do front dela. Vale para a B1 à B6; em 29/12/2026 o humano decidiu uma funcionalidade por vez, da B7 em diante.
10. Contrato da B8 aprovado em 29/12/2026: importação só do município de Palmas, com a regra de bairro (Sul, Norte e os quatro nomes; sem nada reconhecível, vazio) e Luzimangues fora (é distrito de Porto Nacional).
11. Contrato da B9 aprovado em 29/12/2026: CEP obrigatório no cadastro manual, com a intenção de torná-lo obrigatório também no banco quando o banco de produção for recriado; validação em lote de candidatos com as regras da seção "Contrato da B9".
