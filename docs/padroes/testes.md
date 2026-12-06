# Testes

Todo código novo ou alterado vem com testes criados ou atualizados no mesmo PR. Os testes rodam na CI a cada PR.

## Estrutura de pastas (definida em 06/12/2026)

Os testes ficam em `src/test/java/br/com/tastebook`, separados primeiro pelo tipo e, dentro de cada tipo, pelo módulo de negócio, espelhando o pacote da classe testada. Assim um teste é encontrado pelo tipo e pelo módulo.

```text
src/test/java/br/com/tastebook/
  unit/                 testes unitários, um subpacote por módulo
    exception/          GlobalExceptionHandlerTest
    <modulo>/           ex.: visitas/, ranking/
  integration/          testes de integração com Spring e Testcontainers
    security/           SecurityIntegrationTest
    database/           MigrationsIntegrationTest
    <modulo>/           ex.: visitas/, contas/
    ApplicationContextIntegrationTest
  architecture/         regras de arquitetura (ModularityTest)
  support/              apoio compartilhado, sem testes:
                        IntegrationTest, TestcontainersConfiguration, TestTastebookApplication,
                        builders e fixtures de dados
```

Regras:

- Teste novo vai para a pasta do seu tipo e para o subpacote do módulo que testa (`unit/visitas/`, `integration/visitas/`).
- Classes que testam classes não públicas usam a API pública do módulo; se não der, pergunte ao humano antes de abrir visibilidade.
- Código de apoio reaproveitado por vários testes vai para `support/`, nunca duplicado.

## Como rodar

| Comando | Roda |
|---|---|
| `mvnw test` | Só `unit/` e `architecture/` (Surefire), rápido e sem Docker |
| `mvnw verify` | Tudo: Surefire e depois `integration/` (Failsafe), com Docker |
| `mvnw verify -Dtest=NomeDoTeste -Dit.test=NomeDoTeste` | Um teste específico |

A separação é feita no `pom.xml`: o Surefire ignora `**/integration/**` e o Failsafe roda `**/integration/**/*Test.java`.

## Que tipo de teste usar

| Tipo | Quando | Como |
|---|---|---|
| Unitário | Funções simples, sem etapas sensíveis: mappers, validações, cálculos isolados, `GlobalExceptionHandler` | JUnit 5 + AssertJ, sem Spring; dependências com Mockito quando preciso |
| Integração | Fluxos e endpoints sensíveis que precisam de garantia ponta a ponta: publicar visita, notas e ranking, excluir conta, permissões de rotas, consultas do repository | `@SpringBootTest` + `MockMvc` + Testcontainers (Postgres real) |
| Arquitetura | Fronteiras entre módulos | `ModularityTest` (Spring Modulith) |

## Convenções

- Nome da classe: `<Classe>Test` para unitário e `<Assunto>IntegrationTest` para integração. Classes de teste de integração precisam terminar em `Test` para o Failsafe encontrá-las.
- Nome do método descreve o comportamento: `protectedRouteWithoutTokenReturns401`.
- Um comportamento por teste; padrão arrange, act, assert.
- Testes de integração usam a anotação `@IntegrationTest` (em `support/`), que junta `@SpringBootTest`, o perfil `test` e o Postgres do Testcontainers. O Docker precisa estar rodando.
- Testes de integração que gravam no banco usam `@Transactional` para desfazer as mudanças ao final de cada teste.
- Autenticação nos testes com `jwt()` do Spring Security Test, nunca com token real.
- Testes de rota protegida cobrem os três casos: sem token (401), com papel errado (403) e com papel certo.

## Testes existentes

| Teste | Pasta | Cobre |
|---|---|---|
| `ApplicationContextIntegrationTest` | `integration/` | Contexto sobe com Postgres |
| `MigrationsIntegrationTest` | `integration/database/` | Migrações aplicadas no Postgres 17 e regras do esquema |
| `SecurityIntegrationTest` | `integration/security/` | Health público, rota sem token 401, erro em `ProblemDetail` |
| `GlobalExceptionHandlerTest` | `unit/exception/` | Status e mensagens do tratamento de erros |
| `ModularityTest` | `architecture/` | Fronteiras dos módulos |

## Sugestões para adotar (aguardando decisão)

| Prática | O que traz |
|---|---|
| JaCoCo com cobertura mínima na CI | Mostra o que ficou sem teste e impede queda de cobertura |
| PIT (testes de mutação) | Mede se os testes pegam erros de verdade, não só se passam pelo código |
| Testes de contrato do OpenAPI | Garante que a API não quebra o web e o app |
| Testes de carga com k6 ou Gatling | Confere a meta de feed em até 2 s antes do lançamento |
| OWASP ZAP (DAST) no staging | Procura falhas de segurança com a API rodando |
| Testes end-to-end do web com Playwright | Cobre os fluxos do usuário quando o front existir |
