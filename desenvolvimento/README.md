# Desenvolvimento

Esta pasta acompanha a construção do Tastebook: o que cada fase deve entregar, como implementar, as etapas, e os relatórios de cada sessão de trabalho. A documentação do produto e da arquitetura fica em [../docs/](../docs/README.md).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| [fases/](fases/) | Um arquivo por fase: objetivo, entregas, etapas, critérios de pronto e decisões tomadas |
| [sessoes/](sessoes/) | Um relatório por dia de trabalho, `AAAA-MM-DD.md`, com o que foi feito, as escolhas e as decisões |
| [agentes.md](agentes.md) | Time de agentes do backend: papéis, fluxo de trabalho, comunicação com o frontend e como retomar |

## Fases

| Fase | Arquivo | Situação |
|---|---|---|
| 0. Fundação do repositório | [fase-00-fundacao.md](fases/fase-00-fundacao.md) | Concluída |
| 1. Cadastro, login e perfil (API) | [fase-01-login-e-perfil.md](fases/fase-01-login-e-perfil.md) | Concluída |

## Etapas do MVP

Decidido com o humano em 07/12/2026: depois da fase 1, o trabalho segue em etapas verticais. Cada etapa entrega API e front juntos e termina com algo usável, sem trocar a arquitetura: a API continua um monolito modular, com os módulos previstos no `AGENTS.md`. O modelo de dados e o contrato crescem a cada etapa, por migrações novas (ver "Mudanças previstas" no [modelo de dados](../docs/arquitetura/modelo-de-dados.md)) e pelas ADRs 0006 a 0009.

| Etapa | Entrega | Pronta quando | Situação |
|---|---|---|---|
| [A. Base ponta a ponta](fases/etapa-a-base-ponta-a-ponta.md) | Repositório do front, login pelo Supabase, cadastro do perfil com busca de cidade, tela de perfil; API publicada no Render ([ADR 0005](../docs/decisoes/0005-hospedagem-da-api-no-render.md)) e front na Vercel | Uma pessoa cria a conta e vê o próprio perfil no site publicado | Em andamento |
| [B. Núcleo do MVP](fases/etapa-b-nucleo-do-mvp.md) | Restaurantes importados de dados abertos e validados pela equipe, ou cadastrados por ela (rota de `ADMIN`), busca de restaurante, nova visita sem fotos (estrelas, pratos com nota, comentário), página do restaurante com cardápio da galera e "quem já foi", feed "Todos" | Uma pessoa posta uma visita e ela aparece no feed e na página do restaurante | Em andamento |
| [C. Social](fases/etapa-c-social.md) | Editar e apagar visita, perfil com abas, seguir, feed "Amigos", "Quero ir", curtir, "Mais bem avaliados", bloquear, comentar e denunciar | Um grupo de amigos usa entre si | Não iniciada |
| D. Fotos | Envio direto ao Storage com URL assinada, galeria no post, fotos do ambiente e dos pratos, foto e capa do perfil, capa do restaurante, denúncia de fotos | Visita completa como no PRD | Não iniciada |
| E. Mapa, ranking e passaporte | Mapa com pinos "Já fui" e "Quero ir", ranking por cidade com filtro por cozinha, passaporte de sabores e "Perto de mim" | Critérios de produto do PRD atendidos | Não iniciada |
| F. Regras, LGPD e acabamento | Excluir conta com guarda legal, textos legais, medição de uso, versão para computador, PWA, e-mail próprio (SMTP) | Pronto para o teste com amigos (etapa 6 do roadmap do PRD) | Não iniciada |

- As regras das fotos (etapa D) estão na [ADR 0007](../docs/decisoes/0007-fotos-e-moderacao.md); a tabela `photos` já existe.
- O mapa (etapa E) usa mapas abertos ([ADR 0008](../docs/decisoes/0008-mapa-aberto.md)).
- A linha de chegada da etapa F é o teste fechado com 20 a 50 convidados adultos, sem data fixa. A abertura ao público é um plano posterior.
- **Ritmo, decidido em 29/12/2026:** uma funcionalidade por vez. A API é feita, validada e mesclada; depois o plano vai para o front; a próxima começa quando o front publicar a atual.
- **Autorizações, decididas em 29/12/2026:** com o plano da etapa aprovado, o supervisor faz commit, push e PR assim que o QA aprovar cada tarefa. O merge é sempre do humano.
- O módulo `localidades` (cidades fora de `contas`) entra no início da etapa B, quando restaurantes passam a usar cidade.
- Cada etapa ganha um arquivo em [fases/](fases/), escrito com o humano antes de começar.

## Tarefas futuras

| Tarefa | Quando |
|---|---|
| Moderação automática de fotos no servidor | Obrigatória antes de abrir ao público |
| Idade mínima e verificação de idade | Obrigatória antes de abrir ao público, com o jurídico |
| Backup do banco | Sem data, por decisão do humano |
| Planos pagos (Render, Supabase) e troca do storage | Antes de convidar testadores, ou quando os limites gratuitos apertarem |
| Domínio e marca | No plano de lançamento |

## Modelo de relatório de sessão

```markdown
# Sessão AAAA-MM-DD

## Objetivo
## O que foi feito
## Escolhas e motivos
## Decisões do humano
## Pendências e perguntas
```
