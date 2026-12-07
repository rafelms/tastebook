# Ambientes, logs e observabilidade

## Perfis do Spring

| Perfil | Quando | Banco | Logs |
|---|---|---|---|
| `dev` (padrão) | Máquina do desenvolvedor | Postgres do `compose.yaml`, iniciado pelo Spring Boot Docker Compose Support | Texto legível; pacote `br.com.tastebook` em `DEBUG` |
| `prod` | Staging e produção | Supabase, por `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | JSON no formato ECS; `INFO` |
| `test` | `mvnw verify` e CI, ativado por `@IntegrationTest` | Postgres 17 em Testcontainers | Igual ao `dev` |

Staging e produção usam o mesmo perfil `prod` com variáveis diferentes, para que o que foi testado no staging seja exatamente o que vai para produção.

Arquivos: `application.yaml` (comum), `application-dev.yaml`, `application-prod.yaml`, `logback-spring.xml` e, nos testes, `src/test/resources/application-test.yaml`.

No `dev` e no `test` o Flyway também roda `db/local/V0__stub_auth.sql`, que cria um `auth.users` mínimo no Postgres puro. Em `prod` ele não roda, porque o Supabase já tem o schema `auth`.

Em `prod` o Flyway usa `baseline-on-migrate` com `baseline-version: 0`, porque o schema `public` do Supabase já vem com objetos da própria plataforma. Na primeira subida ele cria o histórico na versão 0 e aplica da V1 em diante, sem tocar no que já existia. `clean-disabled` fica ligado para que nada apague o banco.

## Variáveis de ambiente

| Variável | Perfil | Uso |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | todos | `dev` ou `prod` |
| `SUPABASE_URL` | todos | URL do projeto Supabase; define emissor e JWKS do JWT. Sem ela, aponta para o Supabase local (`http://127.0.0.1:54321`) |
| `DB_URL` | `prod` | JDBC do Postgres do Supabase |
| `DB_USERNAME` | `prod` | Papel próprio da API no banco |
| `DB_PASSWORD` | `prod` | Senha desse papel |

## Rodar localmente

Requisitos: JDK 21 e Docker Desktop em execução.

```powershell
$env:JAVA_HOME = "C:\Users\Rafael\.jdks\ms-21.0.10"; .\mvnw.cmd spring-boot:run
```

Com a aplicação no perfil `dev`, a documentação da API fica em http://localhost:8080/swagger-ui.html.

O Postgres do `compose.yaml` fica na porta `55432` da máquina (banco, usuário e senha `tastebook`), fora da `5432` padrão para não conflitar com outros bancos locais. O Spring Boot descobre a porta sozinho pelo Docker Compose; os testes usam Testcontainers em porta aleatória e não dependem dela.

## Observabilidade

- Hoje: Actuator com `health` e `info` públicos; `modulith` exposto só no perfil `dev`.
- Planejado para quando houver produção: métricas com Micrometer expostas em `/actuator/prometheus`, coletadas pelo Prometheus e exibidas no Grafana. O endpoint de métricas não deve ficar público.
- Logs em JSON no `prod` já deixam a coleta por qualquer agregador pronta.
