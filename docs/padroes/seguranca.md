# Segurança e DevSecOps

O repositório é público, então segurança é prioridade desde o primeiro commit.

## Segredos

- Nenhuma chave, token, senha ou URL com credencial no código, em arquivos de configuração versionados ou em commits. Vale para backend e frontend.
- Valores vêm de variáveis de ambiente. A lista de variáveis fica em `.env.example`, sempre sem valores.
- `.env` e variações estão no `.gitignore`.
- Na CI, segredos ficam nos GitHub Environments; em produção, no gerenciador de segredos da hospedagem.
- A chave de serviço do Supabase só existe no backend, nunca no front.
- Gitleaks (CI) e a proteção de push do GitHub barram segredo commitado por engano.

## Autenticação e autorização

- O Supabase Auth emite o JWT assinado com ES256 (chave assimétrica do projeto); a API valida assinatura, emissor (`${SUPABASE_URL}/auth/v1`) e audiência (`authenticated`) pelo JWKS. O algoritmo aceito é fixado em `jws-algorithms: ES256`, porque o padrão do Spring é só RS256. Se o Supabase trocar o tipo de chave, essa propriedade precisa acompanhar.
- A API é stateless: sem sessão, sem CSRF (não há cookie de sessão).
- **Menor privilégio:** toda rota exige autenticação por padrão (`SecurityConfig`). Uma rota pública precisa estar documentada aqui e liberada explicitamente.

### Papéis

| Papel | Quem | Pode |
|---|---|---|
| Anônimo | Qualquer um | Só `/actuator/health` e `/actuator/info` |
| `USER` | Pessoa logada | Ler posts, restaurantes, pratos e perfis; criar, editar e apagar as próprias visitas, fotos e comentários; seguir, curtir, bloquear, denunciar, excluir a própria conta |
| `ADMIN` | Equipe do Tastebook | Tudo de `USER` mais cadastrar e ocultar restaurantes e tratar denúncias |

- Regras de "dono do recurso" (só o autor edita a própria visita) ficam no service, comparando o `sub` do JWT com o autor, e retornam 403 quando não batem.
- **Origem do papel (decidido em 06/12/2026, ADR 0004):** o papel `ADMIN` fica numa tabela do nosso banco, não no token do Supabase. Qualquer JWT válido é `USER`. Nas rotas de equipe, a API consulta a tabela a cada requisição, então conceder ou retirar o papel vale na hora, sem esperar novo login.
- Modelo: tabela `user_roles` (`profile_id` FK de `profiles` com cascade, `role` com check `ADMIN`, `granted_at`), criada na migração V2, separada de `profiles` para que o perfil continue só com dados públicos.
- Conceder o papel `ADMIN` é feito só por SQL ou migração de dados, nunca por endpoint, no início.
- Rotas de equipe ficam em `/api/admin/**` e são barradas em dois pontos: no `SecurityConfig`, antes de ler corpo e parâmetros, e no controller, com `@PreAuthorize(AdminGuard.IS_ADMIN)` (módulo `contas`). O `AdminGuard` lê o `sub` do JWT e consulta `user_roles`; sem a linha, a resposta é 403 em `ProblemDetail`.
- Rate limiting: `RateLimiter` (módulo `ratelimit`, Bucket4j em memória) com uma `RateLimitPolicy` por tipo de rota. Vale para uma instância da API; com mais de uma, os contadores passam para um armazenamento compartilhado.

### Rotas públicas hoje

| Rota | Motivo |
|---|---|
| `/actuator/health/**` | Checagem de saúde da hospedagem |
| `/actuator/info` | Versão da aplicação |
| `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**` | Documentação da API (Swagger). Só no perfil `dev`; em `prod` e `test` fica desligada e as rotas exigem token |

## Implementação segura (obrigatória em todo código novo)

Toda classe nova que recebe dados de fora (controller, DTO, entidade, upload) é construída já protegendo os caminhos abaixo. Esta lista é o mínimo: qualquer outro vetor percebido durante a implementação também deve ser tratado, e o humano avisado.

### Validação de entrada (Bean Validation)

- Todo DTO de entrada tem restrições do Spring Validation em cada campo: `@NotNull`/`@NotBlank`, `@Size` com máximo explícito em todo texto e lista, `@Min`/`@Max` ou `@DecimalMin`/`@DecimalMax` em números, `@Pattern` em formatos (ex.: `username`), `@Email` quando couber.
- Controllers usam `@Valid` no corpo e `@Validated` na classe para validar parâmetros de rota e de consulta (incluindo `page` e `size`).
- Entidades JPA repetem as restrições principais (`@Column(length = ...)`, `@NotNull`, `@Size`) e o banco tem `check` e `not null` equivalentes. A validação existe em três camadas: DTO, entidade e banco.
- Nenhum texto sem limite de tamanho; nenhuma lista sem limite de itens.
- Todo nome ou texto obrigatório usa `@VisibleText` (módulo `comum`), que recusa texto sem nenhum caractere visível.
- Texto de usuário não aceita caracteres de controle nem os que invertem a ordem de leitura (bidirecionais); em comentários, a quebra de linha é permitida. Todo campo de texto e parâmetro de busca usa `@SafeText` (módulo `comum`), que também recusa quebras de linha especiais e surrogate solto.
- Texto de usuário é guardado e devolvido como texto puro, em JSON. O front nunca o exibe como HTML.
- Se um texto de usuário for enviado a um modelo de IA (hoje nenhum é), ele entra só como dado, separado das instruções, e a resposta do modelo não executa ações nem é tratada como confiável. Não se tenta barrar prompt injection com lista de frases proibidas.
- Número com casa decimal em campo inteiro é recusado com 400, em vez de truncado.
- Lista acima do limite é recusada antes de validar item por item, e o mapa `errors` traz no máximo 20 entradas, na resposta e no log.
- O log não traz valor enviado pela pessoa: erros de banco registram tipo, SQLState e constraint, e o driver roda com `logServerErrorDetail=false`. Não ligar `hibernate.jdbc.batch_size` global: quando um lote falha, o insert inteiro vai para o log.
- Exceção provisória: os erros 500 registram a exceção completa enquanto o projeto está em desenvolvimento. Revisar antes de abrir ao público.
- Campos que o cliente não pode definir (autor, papel, contadores, datas) nunca vêm do DTO: o service preenche a partir do JWT e do servidor.

### SQL injection

- Consultas só com parâmetros (`:nome` em `@Query`, `?` no `JdbcTemplate`). Nunca concatenar entrada do usuário em SQL, JPQL ou `order by`.
- Termo de busca em `like` passa sempre por `SearchTerms.escapeLike`, que também cobre os caracteres que o `unaccent` transforma em curinga. O tamanho mínimo é medido por `SearchTerms.significantLength`, que ignora espaços e acentos soltos, para uma busca vazia na prática não listar tudo.
- Ordenação e filtros dinâmicos aceitam apenas valores de uma lista fechada (enum), nunca o nome de coluna vindo do cliente.

### Abuso, DoS e DDoS

- **Rate limiting** por usuário (id do JWT) e por IP nas rotas de escrita e nas rotas caras (publicar visita, comentar, curtir, denunciar, upload, busca), respondendo 429 com `ErrorType.TOO_MANY_REQUESTS`. O limite de envios do RF-39 é uma dessas regras.
- Tamanho máximo do corpo da requisição: 16 KB (`RequestBodyLimitFilter`, primeiro filtro da cadeia, antes da autenticação). Com `Content-Length` acima do limite a requisição é recusada sem ler o corpo; sem `Content-Length` (envio em partes), a leitura para ao passar do limite. Nos dois casos a resposta é 413 com `ErrorType.CONTENT_TOO_LARGE`. Fotos não passam pela API (vão direto ao Storage), então o limite vale para todo JSON.
- Paginação com tamanho máximo (50) em toda lista; nenhuma consulta sem limite.
- Timeouts em chamadas externas (Supabase Auth, Storage) e no pool de conexões do banco.
- Proteção contra DDoS volumétrico fica na borda (CDN ou proxy da hospedagem); a API cuida do abuso por usuário.

### Upload de fotos

As fotos vão do cliente direto para o Supabase Storage por URL assinada (ver system design). As proteções ficam em três pontos:

| Ponto | Proteção |
|---|---|
| Bucket no Storage | Bucket privado, tipos permitidos só `image/jpeg`, `image/png` e `image/webp`, e tamanho máximo de 2 MB por arquivo. O app reduz a foto antes do envio (originais de até 25 MB, 1600 px no lado maior) |
| API ao emitir a URL assinada | Só para usuário autenticado, com limite de quantidade por prato (3), por visita (10) e por hora, caminho do objeto gerado pela API (o cliente não escolhe nome nem pasta) e validade curta |
| API ao registrar a foto na visita | Confere tamanho, confere o tipo real pelos primeiros bytes do arquivo (assinatura JPEG, PNG ou WebP), não pela extensão nem pelo `Content-Type` informado, e confere largura e altura máximas lendo só o cabeçalho, antes de decodificar a imagem. Depois recria a imagem do zero e guarda só a versão recriada. Arquivo que não passa é apagado do Storage e a requisição recebe 422 |

- Nunca aceitar arquivos compactados (zip, gz, rar e similares), PDFs, SVG ou qualquer formato que não seja imagem raster.
- Nunca descompactar ou decodificar arquivo enviado pelo usuário sem antes checar tamanho e dimensões, para evitar "bombas" de descompressão que esgotam a memória do servidor.
- Remover metadados (EXIF, incluindo localização GPS) das fotos, por privacidade (LGPD). O servidor garante isso ao recriar a imagem ([ADR 0007](../decisoes/0007-fotos-e-moderacao.md)). O consumo de memória é medido na etapa D, por causa dos 512 MB do servidor.
- Sem antivírus: recriar a imagem descarta o que não é imagem.
- No teste fechado, a foto aparece na hora, com filtro de nudez no aparelho, denúncia e remoção pela equipe. O filtro do aparelho pode ser burlado e não conta como proteção do servidor. A moderação automática no servidor é obrigatória antes de abrir ao público.

### Outros cuidados

- Respostas de erro sem stack trace, SQL ou detalhes internos (já garantido pelo `GlobalExceptionHandler` e pelo perfil `prod`).
- Checar dono do recurso no service em toda edição e exclusão (IDOR).
- Não expor ids sequenciais nem dados de conta (e-mail) em responses.
- CORS só para as origens do front, lidas de `CORS_ALLOWED_ORIGINS` (lista separada por vírgula, aceita padrões como `https://tastebook-web-*.vercel.app`), só em `/api/**`, com os métodos usados, os cabeçalhos `Authorization` e `Content-Type` e sem credenciais de cookie. No `prod` a variável é obrigatória; no `dev` o padrão é `http://localhost:5173`. Testado em `integration/security/CorsIntegrationTest`.
- Cabeçalhos de segurança da página ficam no front (`vercel.json`); a API só responde JSON.
- Logs nunca registram token, senha, e-mail ou conteúdo de arquivo.

## Pipeline de segurança (CI)

| Ferramenta | Arquivo | O que verifica |
|---|---|---|
| Build e testes | `.github/workflows/ci.yml` | Compila e roda testes unitários e de integração em cada PR e push na `main` |
| Semgrep | `.github/workflows/security.yml` | Análise estática (SAST): regras Java, OWASP Top 10 e segredos |
| Trivy | `.github/workflows/security.yml` | Vulnerabilidades em dependências, segredos e configuração; falha em HIGH e CRITICAL com correção disponível |
| Gitleaks | `.github/workflows/security.yml` | Segredos em todo o histórico do Git |
| Dependabot | `.github/dependabot.yml` | PRs semanais de atualização de Maven e GitHub Actions; mensal do Docker Compose. Espera 7 dias após cada versão nova ser publicada (cooldown) e não propõe versão principal nova do Postgres, que segue a do Supabase (hoje 17) |

- As actions são fixadas por SHA de commit (com a versão no comentário) para evitar troca maliciosa de tag.
- Os workflows rodam com `permissions: contents: read` e só ganham `security-events: write` onde enviam resultados para a aba Security.
- A varredura de segurança também roda toda segunda-feira, para pegar vulnerabilidades novas em dependências paradas.

## Proteções no GitHub (aplicadas em 06/12/2026)

| Proteção | Configuração proposta |
|---|---|
| Ruleset da `main` | Exigir PR; exigir os checks `Build e testes`, `Semgrep`, `Trivy` e `Gitleaks` verdes; bloquear force push e exclusão da branch; 0 aprovações obrigatórias enquanto só há um dev |
| PRs de fora | Limite de interação "somente colaboradores" até 06/06/2027 (o GitHub permite no máximo 6 meses; renovar antes de vencer) e aprovação obrigatória para workflows de qualquer contribuidor externo |
| Segredos | Secret scanning e push protection ligados |
| Dependências | Dependabot alerts e security updates ligados |
| Vulnerabilidades | Relato privado de vulnerabilidades ligado, com `SECURITY.md` |
| Revisão | `CODEOWNERS` com `@rafelms`, sem pedido automático de review a outras pessoas |
| Branches | "Automatically delete head branches" desligado: branches remotos ficam no GitHub; só os locais são apagados ao fim de cada tarefa (ver `AGENTS.md`) |

Num repositório público o GitHub não permite desligar totalmente PRs vindos de forks; o limite de interação e o ruleset impedem que algo de fora seja comentado, aberto ou mesclado sem o dono.
