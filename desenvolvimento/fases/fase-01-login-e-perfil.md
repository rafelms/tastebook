# Fase 1. Cadastro, login e perfil

- **Situação:** implementada; falta mesclar os PRs do limite do corpo e da cidade e aplicar a V8 no Supabase
- **Base no PRD:** semana 1 da etapa 4; RF-01, RF-02, RF-03, RF-80 e RF-85

## Objetivo

Uma pessoa entra pelo Supabase Auth (e-mail; Google depois), completa o perfil na primeira vez e consegue ver e editar o próprio perfil e ver o perfil público de outras pessoas. A API passa a reconhecer quem é da equipe (`ADMIN`).

## Fora desta fase

Seguir e deixar de seguir (fase 4), foto de avatar (fase de fotos), excluir conta e bloquear (fase 6), login com Google no front (repositório do front).

## Entregas

| Entrega | Detalhe |
|---|---|
| Módulo `contas` | `br.com.tastebook.contas`: controller, service, repository, DTOs e entidade `Profile` |
| Onboarding | Primeira chamada sem perfil recebe 404 em `GET /api/me`; o front abre o cadastro e chama `POST /api/me` |
| Meu perfil | `GET /api/me` e `PATCH /api/me` |
| Perfil público | `GET /api/profiles/{username}` com nome, @usuário, cidade, cor do avatar, seguidores e seguindo |
| Disponibilidade de @usuário | `GET /api/profiles/username-availability?username=` para o cadastro avisar antes de enviar |
| Papel `ADMIN` | Componente que consulta `user_roles` e é usado com `@PreAuthorize` só nas rotas de equipe; nenhuma rota de equipe nesta fase, só o mecanismo e os testes |
| Rate limiting | Infraestrutura de limite por usuário aplicada às rotas de escrita desta fase |

## Endpoints propostos

| Método e rota | Quem | Sucesso | Erros |
|---|---|---|---|
| `GET /api/me` | `USER` | 200 com o perfil | 404 se ainda não tem perfil |
| `POST /api/me` | `USER` | 201 com `Location` | 400 validação, 409 perfil já existe ou @usuário em uso |
| `PATCH /api/me` | `USER` | 200 | 400 validação, 404 sem perfil |
| `GET /api/profiles/{username}` | `USER` | 200 | 404 |
| `GET /api/profiles/username-availability` | `USER` | 200 `{ available }` | 400 formato inválido |

O id do perfil sempre vem do `sub` do JWT, nunca do corpo.

## Validações

| Campo | Regra |
|---|---|
| `username` | Obrigatório, 3 a 30 caracteres, `^[a-z0-9_.]{3,30}$`, único |
| `displayName` | Obrigatório, 1 a 60 caracteres sem contar espaços nas pontas |
| `cityId` | Opcional, código IBGE de 7 dígitos que existe em `cities` (senão 422); no PATCH, `0` remove a cidade |
| `avatarColor` | Opcional, inteiro de 0 a 7 (padrão 0) |

## Testes previstos

| Pasta | Teste |
|---|---|
| `unit/contas/` | Mapeamento entidade para response, normalização do `username` |
| `integration/contas/` | Fluxo completo: sem perfil 404, cria 201, cria de novo 409, @usuário repetido 409, edição, perfil público, validações 400, sem token 401 |
| `integration/contas/` | Papel `ADMIN`: usuário com linha em `user_roles` passa, sem linha recebe 403 |
| `integration/contas/` | Rate limiting: acima do limite recebe 429 |

## Perguntas para o humano

1. O @usuário pode ser trocado depois do cadastro? Proposta: não nesta fase.
2. Cidade é texto livre ou lista fechada (Palmas e região)? Proposta: texto livre.
3. Rate limiting: biblioteca Bucket4j em memória, valendo para uma instância só da API. Quando houver mais de uma instância, passa para um armazenamento compartilhado. Limite proposto nesta fase: 10 escritas de perfil por minuto por usuário.
4. `GET /api/profiles/{username}` exige login (todo o app é para logados) ou fica público para compartilhar link de perfil? Proposta: exige login, como o resto.

## Decisões tomadas

| Data | Pergunta | Decisão |
|---|---|---|
| 06/12/2026 | 1. Troca de @usuário | Não nesta fase |
| 06/12/2026 | 2. Cidade | Lista fechada do IBGE numa tabela própria (`cities`, migração V8), carregada do CSV de municípios enviado pelo humano; busca em `GET /api/cities` |
| 06/12/2026 | 3. Rate limiting | Bucket4j em memória, 10 escritas de perfil por minuto por usuário |
| 06/12/2026 | 4. Perfil público | Exige login |
