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

Decidido com o humano em 07/12/2026: depois da fase 1, o trabalho segue em etapas verticais. Cada etapa entrega API e front juntos e termina com algo usável, sem mudar a arquitetura: os módulos, o modelo de dados (V1 a V8) e o contrato OpenAPI continuam os mesmos, e cada etapa só acrescenta endpoints e telas.

| Etapa | Entrega | Pronta quando | Situação |
|---|---|---|---|
| [A. Base ponta a ponta](fases/etapa-a-base-ponta-a-ponta.md) | Repositório do front, login pelo Supabase, cadastro do perfil com busca de cidade, tela de perfil; API publicada no Render ([ADR 0005](../docs/decisoes/0005-hospedagem-da-api-no-render.md)) e front na Vercel | Uma pessoa cria a conta e vê o próprio perfil no site publicado | Em andamento |
| [B. Núcleo do MVP](fases/etapa-b-nucleo-do-mvp.md) | Restaurantes cadastrados pela equipe (rota de `ADMIN`), busca de restaurante, nova visita sem fotos (estrelas, pratos com nota, comentário), página do restaurante com cardápio da galera e "quem já foi", feed "Todos" | Uma pessoa posta uma visita e ela aparece no feed e na página do restaurante | Em andamento |
| C. Social | Seguir, feed "Amigos", curtir, comentar, "Quero ir", perfil de outras pessoas com abas | Um grupo de amigos usa entre si | Não iniciada |
| D. Fotos | Envio direto ao Storage com URL assinada, galeria no post, fotos do ambiente e dos pratos | Visita completa como no PRD | Não iniciada |
| E. Mapa, ranking e passaporte | Mapa com pinos "Já fui" e "Quero ir", ranking com filtro por cozinha, estatísticas e passaporte de sabores | Critérios de produto do PRD atendidos | Não iniciada |
| F. Regras, LGPD e acabamento | Excluir conta, bloquear, denunciar, textos legais, versão para computador, PWA | Pronto para o teste com amigos (etapa 6 do roadmap do PRD) | Não iniciada |

- Fotos ficam na etapa D porque dependem de decisões ainda abertas (tamanho máximo, EXIF, antivírus); a tabela `photos` já existe.
- O provedor do mapa (Mapbox ou Google) precisa ser decidido antes da etapa E.
- O módulo `localidades` (cidades fora de `contas`) entra no início da etapa B, quando restaurantes passam a usar cidade.
- Cada etapa ganha um arquivo em [fases/](fases/), escrito com o humano antes de começar.

## Modelo de relatório de sessão

```markdown
# Sessão AAAA-MM-DD

## Objetivo
## O que foi feito
## Escolhas e motivos
## Decisões do humano
## Pendências e perguntas
```
