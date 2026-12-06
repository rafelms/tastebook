# 0001. Backend Spring Boot com Supabase como infraestrutura

- **Data:** 06/12/2026
- **Status:** Aceita

## Contexto

O PRD previa o app falando direto com o Supabase, com regras de acesso em RLS. O produto terá dois fronts (web React e, depois, app Kotlin Multiplatform).

## Decisão

Uma API Spring Boot (Java 21, monolito modular com Spring Modulith) concentra regras de negócio e acesso a dados. O Supabase fica com Postgres, Auth e Storage. A API valida o JWT do Supabase como OAuth2 Resource Server. O RLS fica ligado sem políticas, só para fechar o acesso direto.

## Consequências

- Regras de nota, ranking e moderação num lugar só; cada front só desenha telas.
- Mais trabalho no início (autenticação na API, deploy, contrato OpenAPI).
- Detalhes em `docs/arquitetura/system-design.md`.
