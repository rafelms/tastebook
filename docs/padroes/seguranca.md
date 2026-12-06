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

- O Supabase Auth emite o JWT; a API valida assinatura, emissor (`${SUPABASE_URL}/auth/v1`) e audiência (`authenticated`) pelo JWKS.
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
- Modelo proposto, a confirmar quando as migrações entrarem no repositório: tabela `user_roles` (`profile_id` FK de `profiles` com cascade, `role` com check `ADMIN`, `granted_at`), separada de `profiles` para que o perfil continue só com dados públicos.
- Conceder o papel `ADMIN` é feito só por SQL ou migração de dados, nunca por endpoint, no início.

### Rotas públicas hoje

| Rota | Motivo |
|---|---|
| `/actuator/health/**` | Checagem de saúde da hospedagem |
| `/actuator/info` | Versão da aplicação |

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

Num repositório público o GitHub não permite desligar totalmente PRs vindos de forks; o limite de interação e o ruleset impedem que algo de fora seja comentado, aberto ou mesclado sem o dono.
