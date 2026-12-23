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
| `CORS_ALLOWED_ORIGINS` | todos | Origens do front que podem chamar a API, separadas por vírgula. Obrigatória no `prod`; no `dev` o padrão é `http://localhost:5173` |
| `PORT` | `prod` | Porta HTTP; o Render define sozinho. Sem ela, `8080` |

## Deploy da API (Render)

Decidido na ADR 0005. A API roda no plano gratuito do Render, a partir do `Dockerfile` da raiz; o `render.yaml` descreve o serviço (Blueprint).

- **Imagem:** build com Maven no JDK 21 e execução só com o JRE 21 (Alpine), com usuário sem privilégios e perfil `prod`. A JVM usa no máximo 70% da memória do contêiner, coletor serial e compilação só no primeiro nível, para subir rápido e caber nos 512 MB. Medido localmente com 512 MB: sobe em cerca de 7 segundos e usa cerca de 300 MB.
- **Deploy:** a cada merge na `main` o Render gera a imagem e publica. A checagem de saúde é `/actuator/health`. As migrações do Flyway rodam na subida.
- **Variáveis:** cadastradas no painel do Render (`sync: false` no `render.yaml`), nunca no repositório.
- **Inatividade:** depois de 15 minutos sem acesso o serviço desliga; a primeira requisição seguinte espera a API subir.

Para testar a imagem localmente:

```powershell
docker build -t tastebook-api:local .
```

## Rodar localmente

Requisitos: JDK 21 e Docker Desktop em execução.

Windows:

```powershell
$env:JAVA_HOME = "C:\Users\Rafael\.jdks\ms-21.0.10"; .\mvnw.cmd spring-boot:run
```

Linux:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./mvnw spring-boot:run
```

Com a aplicação no perfil `dev`, a documentação da API fica em http://localhost:8080/swagger-ui.html.

O Postgres do `compose.yaml` fica na porta `55432` da máquina (banco, usuário e senha `tastebook`), fora da `5432` padrão para não conflitar com outros bancos locais. O Spring Boot descobre a porta sozinho pelo Docker Compose; os testes usam Testcontainers em porta aleatória e não dependem dela.

## Observabilidade

- Hoje: Actuator com `health` e `info` públicos; `modulith` exposto só no perfil `dev`.
- Planejado para quando houver produção: métricas com Micrometer expostas em `/actuator/prometheus`, coletadas pelo Prometheus e exibidas no Grafana. O endpoint de métricas não deve ficar público.
- Logs em JSON no `prod` já deixam a coleta por qualquer agregador pronta.
