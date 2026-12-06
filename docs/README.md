# Documentação do Tastebook

Esta pasta guarda a documentação do projeto: produto, regras de negócio, arquitetura, infraestrutura, padrões e decisões. O acompanhamento das fases de desenvolvimento e os relatórios de sessão ficam em [../desenvolvimento/](../desenvolvimento/README.md).

| Pasta | Conteúdo |
|---|---|
| [produto/](produto/prd.md) | PRD: requisitos, regras de negócio, escopo e roadmap |
| [arquitetura/](arquitetura/) | System design, modelo de dados, diagramas |
| [padroes/](padroes/) | Padrões de código, testes e segurança |
| [infra/](infra/ambientes.md) | Ambientes dev e prod, logs, CI/CD e observabilidade |
| [legal/](legal/lgpd.md) | LGPD e como consultar a legislação |
| [decisoes/](decisoes/) | ADRs: o que foi decidido, quando e por quê |

## Como manter

- Toda decisão nova que muda arquitetura, regra de negócio ou infraestrutura ganha um ADR em `decisoes/` e atualiza o documento afetado.
- Um documento desatualizado é um bug: se o código mudou, a documentação muda junto, no mesmo PR.
- Agentes não alteram esta pasta sem orientação do humano (ver `AGENTS.md`).
