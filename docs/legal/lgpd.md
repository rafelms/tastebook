# LGPD e legislação

## Fonte

A referência de leis do projeto é o fork [rafelms/leis](https://github.com/rafelms/leis), também disponível nos arquivos do projeto no Claude.

## Procedimento obrigatório antes de usar uma lei

1. Atualizar o fork a partir do repositório de origem (sincronizar a `main` do fork com o upstream e fazer `pull`).
2. Conferir se o trecho que seria usado mudou ou foi revogado.
3. Só então usar a informação, citando o arquivo e o artigo.
4. Se a mudança afetar algo já planejado ou implementado, avisar o humano antes de seguir.

Atualizar o fork é uma ação fora deste repositório: pedir autorização ao humano e explicar o motivo antes de fazer.

## Requisitos do produto ligados à LGPD

Vindos do PRD; a base legal de cada um ainda será documentada a partir do fork.

| Requisito | Onde |
|---|---|
| Excluir conta e todos os dados (RF-05) | Módulo contas: apaga dados, fotos e o usuário no Auth |
| Consentimento para usar a localização ("Perto de mim") | Front pede permissão; API não guarda a localização do usuário |
| Política de privacidade e termos de uso publicados | Etapa 5 do roadmap |
| E-mail fora do perfil público | Fica só em `auth.users`; `profiles` guarda só dados públicos |
| Logs sem dado pessoal | Ver `docs/padroes/codigo.md` |

## Pendente

- Documentar os artigos da LGPD (Lei 13.709/2018) que se aplicam ao Tastebook, após consultar o fork atualizado.
