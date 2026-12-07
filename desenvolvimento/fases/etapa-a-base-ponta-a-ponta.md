# Etapa A. Base ponta a ponta

- **Situação:** em andamento
- **Base no PRD:** RF-01, RF-02, RF-03, RF-80 e RF-85; semana 1 e parte da semana 6 da etapa 4
- **Repositórios:** API (`rafelms/tastebook`) e front (`rafelms/tastebook-web`)

## Objetivo

Uma pessoa abre o site publicado, cria a conta com e-mail, completa o perfil escolhendo a cidade e vê o próprio perfil e o de outras pessoas. É a primeira vez que front, API e Supabase funcionam juntos fora da máquina de desenvolvimento.

## Fora desta etapa

Foto de avatar, seguir, editar o e-mail ou a senha pelo app, excluir conta.

## Entregas na API

| Entrega | Detalhe |
|---|---|
| Imagem Docker | `Dockerfile` em duas etapas (build com Maven, execução só com o JRE 21), usuário sem privilégios, limites de memória da JVM para caber nos 512 MB do Render |
| Deploy no Render | Serviço web a partir do `Dockerfile`, perfil `prod`, variáveis de ambiente no painel do Render, checagem de saúde em `/actuator/health` |
| CORS | Liberar só a origem do front (variável de ambiente com os domínios da Vercel e `localhost` em dev), métodos usados e o cabeçalho `Authorization` |
| Documentação | `docs/infra/ambientes.md` com o deploy, ADR 0005 já registrada |

## Entregas no front

| Rota | Tela | Comportamento |
|---|---|---|
| `/entrar` | Entrar e criar conta | Google (OAuth) ou e-mail e senha pelo Supabase. Criar conta envia o e-mail de confirmação; a tela avisa para conferir a caixa de entrada |
| `/cadastro` | Completar perfil | Aparece quando `GET /api/me` devolve 404. Campos: @usuário (checa disponibilidade enquanto digita), nome, cidade (busca em `/api/cities` a partir de 2 letras) e cor do avatar. Envia `POST /api/me` |
| `/perfil` | Meu perfil | Avatar com iniciais na cor escolhida, nome, @usuário, cidade, seguidores e seguindo. Botão editar (nome, cidade, cor) com `PATCH /api/me`. Botão sair |
| `/u/:username` | Perfil de outra pessoa | `GET /api/profiles/{username}`; 404 mostra "Perfil não encontrado" |
| `/` | Início | Por enquanto leva ao perfil; o feed entra na etapa B |

- Rotas protegidas: sem sessão vai para `/entrar`; com sessão e sem perfil vai para `/cadastro`.
- Erros da API (`ProblemDetail`) aparecem no campo certo ou como aviso; 429 avisa para esperar um pouco.
- Layout de celular com barra inferior (só Início e Perfil ativos nesta etapa).

## Configuração fora do código

| Onde | O quê | Quem |
|---|---|---|
| Vercel | Projeto ligado ao `tastebook-web`, variáveis `VITE_API_URL`, `VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY` | Humano, com o passo a passo do agente |
| Render | Serviço web ligado ao `tastebook`, variáveis do banco e do Supabase | Humano, com o passo a passo do agente |
| Supabase Auth | URL do site e URLs de redirecionamento com o domínio da Vercel; confirmação de e-mail ligada; provedor Google ligado | Humano |
| Google Cloud | Cliente OAuth (aplicativo da Web) com a URL de retorno do Supabase e a tela de consentimento | Humano, com o passo a passo do agente |

## Testes

- API: teste de integração do CORS (origem permitida e recusada).
- Front: testes de componente das telas de entrar, cadastro (disponibilidade de @usuário, busca de cidade, erros de campo) e perfil, com a API simulada; teste ponta a ponta do redirecionamento de rotas protegidas.

## Critérios de pronto

- [ ] Pessoa nova cria a conta pelo site publicado na Vercel, confirma o e-mail e entra.
- [ ] Completa o perfil com cidade da lista do IBGE e vê o próprio perfil.
- [ ] Abre o perfil de outra pessoa por `/u/<usuario>`.
- [ ] Sair e entrar de novo mantém o perfil.
- [ ] CI verde nos dois repositórios.

## Decisões do humano

Decididas em 07/12/2026:

1. Login por e-mail e senha.
2. Endereço inicial do front: o domínio gratuito da Vercel até o domínio próprio ser registrado.
3. Login com o Google também entra nesta etapa (RF-01), decidido depois da primeira versão publicada.

## Já feito

- Repositório `rafelms/tastebook-web` (público) com a base do front no PR 1 e as mesmas proteções da API: ruleset na `main` com PR e os checks da CI, secret scanning com push protection, alertas e correções do Dependabot, relato privado de vulnerabilidades, interação limitada a colaboradores e aprovação de workflows de contribuidores externos.
