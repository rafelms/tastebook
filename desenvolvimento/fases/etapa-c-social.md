# Etapa C. Social

- **Situação:** planejada, não iniciada. Começa depois da B10
- **Base no PRD:** RF-03, RF-04, RF-06, RF-15 a RF-18 (menos "Perto de mim"), RF-20, RF-64 ("Quero ir"), RF-80, RF-81 e RF-83 a RF-85; regras de negócio 6, 11 e 12
- **Repositórios:** API (`rafelms/tastebook`) e front (`rafelms/tastebook-web`)

## Objetivo

Um grupo de amigos usa o Tastebook entre si.

## Fora desta etapa

- Fotos, incluindo a de perfil e as capas (etapa D).
- Mapa, ranking, passaporte e "Perto de mim" (etapa E). O atalho "Ver no mapa" da RF-83 entra com o mapa.
- Excluir conta (etapa F) e notificações (fora do escopo do PRD).

## Tarefas

Uma por vez, nesta ordem. Em cada uma: contrato aprovado, API com testes, QA, PR, merge do humano, plano para o front e front publicado. Só então começa a próxima.

| # | Tarefa | Módulo | Entrega |
|---|---|---|---|
| C1 | Editar e apagar visita | `visitas` | Só o autor. Médias se ajustam sozinhas, porque são calculadas na leitura |
| C2 | Perfil com abas e estatísticas | `visitas` e `contas` | Lugares visitados, cozinhas diferentes, posts e a aba "Minhas visitas", no próprio perfil e no de outras pessoas |
| C3 | Seguir e feed "Amigos" | `social` (novo) e `feed` | Seguir, deixar de seguir, contadores e filtro "Amigos" |
| C4 | "Quero ir" | `restaurantes` ou `social`, a definir | Salvar e remover pelo feed, pela página do restaurante e pelo perfil, com a aba "Quero ir" |
| C5 | Curtir e "Mais bem avaliados" | `social` e `feed` | Curtida com contador e filtro de visitas com 5 estrelas |
| C6 | Bloquear | `social` | Bloquear, desbloquear e o efeito em perfil, visitas, feed e seguir |
| C7 | Comentar | `social` | Lista e contador de comentários; o autor apaga o próprio. Já nasce respeitando o bloqueio |
| C8 | Denunciar, com painel | `moderacao` (novo) | Denúncia de visita e comentário e fila da equipe para ocultar ou descartar |

## Regras já decididas

- **Bloqueio:** desfaz o seguir dos dois lados; nenhum vê perfil, visitas ou comentários do outro; as notas continuam na média do restaurante; a pessoa bloqueada não é avisada.
- **Denúncia:** o conteúdo some na hora para quem denunciou, e a equipe decide se oculta para todos. Não há ocultação automática por número de denúncias, que permitiria ataque combinado.
- Todos os perfis são públicos para quem está logado, salvo bloqueio.
- "Já fui" vem da visita; "Quero ir" é manual e independente.
- Comentário de 1 a 1.000 caracteres (`check` já existente no banco).

## Critérios de aceite de toda tarefa

- Segurança dos dados enviados, como na [etapa B](etapa-b-nucleo-do-mvp.md), e `docs/padroes/seguranca.md`.
- Dono conferido no service em toda edição e exclusão, com teste de outra pessoa tentando.
- Listas que crescem sem limite com cursor; contadores buscados em lote, nunca um por item.
- Limite por usuário nas rotas de escrita.
- Depois da C6, toda rota que mostra pessoa ou conteúdo de pessoa tem teste com bloqueio nos dois sentidos.

## Pontos a levar ao humano no contrato

1. **C1:** o que pode ser editado (proposta: tudo, menos o restaurante) e o que acontece com o prato que ficou sem nenhuma avaliação.
2. **C3 e C6, feed:** o feed precisa filtrar por quem a pessoa segue e por bloqueio sem deixar páginas incompletas. Ler `follows` e `blocks` por SQL em outro módulo seria uma nova exceção. Proposta: o módulo `social` devolve os ids e a consulta os recebe como parâmetro, com medição de volume. O sentido das dependências entre `contas`, `social`, `visitas` e `feed` precisa ficar sem ciclos.
3. **C6:** quem está bloqueado recebe 404 no perfil, para não saber do bloqueio.
4. **C7:** se o autor da visita também pode apagar comentários dos outros nela.
5. **C8:** os motivos do banco hoje são `spam`, `improper_photo`, `offensive`, `fake_review` e `other`; faltam textos em português e a confirmação da lista.
6. **C8:** se quem teve o conteúdo ocultado é avisado e pode contestar (ver Lei 15.211/2025, art. 30, em [lgpd.md](../../docs/legal/lgpd.md)).
7. Limites por usuário de curtir, seguir, comentar e denunciar.
8. Pedido do front: devolver o 409 de @usuário também em `errors.username`.
9. Situação "fechado" para restaurante: exige rever a consulta do feed (ver "Pontos críticos para mudanças" no [modelo de dados](../../docs/arquitetura/modelo-de-dados.md)).

## Critérios de pronto

- [ ] Uma pessoa segue outra e vê as visitas dela no filtro "Amigos".
- [ ] Curte, comenta e salva em "Quero ir", e os contadores e a lista do perfil acompanham.
- [ ] Edita e apaga só as próprias visitas, e as médias mudam.
- [ ] Bloqueio some com o conteúdo nos dois sentidos, em todas as telas.
- [ ] Uma denúncia chega ao painel, e a equipe oculta o conteúdo para todos.
- [ ] CI verde nos dois repositórios.
