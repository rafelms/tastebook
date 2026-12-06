# 0004. Repositório, papel de administrador, paginação e pacote

- **Data:** 06/12/2026
- **Status:** Aceita

## Decisões

| Tema | Decisão | Motivo |
|---|---|---|
| Repositório | A API fica na raiz deste repositório, com Maven. O front React fica em outro repositório, publicado na Vercel | Cada stack com seu repositório e sua CI, porque o projeto vai crescer bastante |
| Papel de administrador | O papel `ADMIN` fica numa tabela do nosso banco, consultada pela API nas rotas de equipe | Muda na hora, fica sob nosso controle e custa uma consulta só nas poucas requisições de equipe |
| Paginação | Cursor no feed e nas listas que crescem sem limite; páginas numeradas nas listas menores, conforme a finalidade do endpoint | O feed não repete nem pula post; as listas menores mostram total e página |
| Pacote | `br.com.tastebook` (groupId `br.com.tastebook`) no lugar de `org.example.tastebook` | Nome do produto em vez do nome genérico do gerador |

## Consequências

- O system design completo, que previa monorepo, fica substituído neste ponto. Ver `docs/arquitetura/system-design.md`.
- A tabela de papéis entra nas migrações quando elas forem trazidas para o repositório. Ver `docs/padroes/seguranca.md`.
- Regras de paginação em `docs/padroes/codigo.md`.
