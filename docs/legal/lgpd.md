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
| Excluir conta (RF-05) | Módulo contas: apaga dados, fotos e o usuário no Auth; mantém só a guarda legal ([ADR 0009](../decisoes/0009-exclusao-de-conta-e-guarda-legal.md)) |
| Consentimento para usar a localização ("Perto de mim") | Front pede permissão; API não guarda a localização do usuário |
| Política de privacidade e termos de uso publicados | Etapa F, preparados a partir do fork e revisados por uma pessoa da área jurídica antes de abrir ao público |
| E-mail fora do perfil público | Fica só em `auth.users`; `profiles` guarda só dados públicos |
| Logs sem dado pessoal | Ver `docs/padroes/codigo.md` |

## Artigos já consultados

Lidos em 29/12/2026 direto no repositório de origem, `ctresb/leis` (pasta `federal/`), só leitura. O fork não foi atualizado. A leitura é técnica e não substitui a revisão jurídica.

| Norma | Artigo | O que diz | Efeito no projeto |
|---|---|---|---|
| Lei 13.709/2018 (LGPD), `leis-ordinarias/2018/lei-13709-2018-08-14.md` | 16 | Dados são eliminados ao fim do tratamento; podem ser conservados, entre outros casos, para cumprir obrigação legal | Exclusão imediata, com guarda só do necessário |
| LGPD | 18, VI | A pessoa pode pedir a eliminação dos dados tratados com consentimento, exceto nos casos do art. 16 | RF-05 |
| Lei 12.965/2014 (Marco Civil), `leis-ordinarias/2014/lei-12965-2014-04-23.md` | 15 | Pessoa jurídica com fins econômicos guarda os registros de acesso por 6 meses, sob sigilo | Registros de acesso em área restrita |
| Marco Civil | 21 | Responsabilidade se não remover, depois de notificado, nudez divulgada sem autorização | Denúncia e remoção pela equipe |
| Decreto 8.771/2016, `decretos/2016/dec-8771-2016-05-11.md` | 13 | Controle estrito de acesso aos registros, retenção mínima e exclusão ao fim do prazo | Prazo e acesso restrito |
| Lei 15.211/2025, `leis-ordinarias/2025/lei-15211-2025-09-17.md` | 1º | Vale também para serviços de acesso provável por crianças e adolescentes, com destaque para interação social | Pode alcançar o Tastebook aberto ao público |
| Lei 15.211/2025 | 9º, § 1º | Para conteúdo ou serviço impróprio a menores, a autodeclaração de idade não basta | Declarar ter 18 anos não resolve |
| Lei 15.211/2025 | 24, 27 a 30 | Conta de até 16 anos vinculada ao responsável, comunicação de abuso às autoridades, retirada após notificação e direito de contestar | A avaliar com o jurídico |

## Pendente

- **Antes de abrir ao público:** definir com o jurídico a idade mínima e a verificação de idade. O teste fechado é só com convidados adultos.
- Confirmar com o jurídico se o art. 15 do Marco Civil já se aplica e a base para guardar o conteúdo denunciado.
- Definir o responsável pelos dados e o e-mail de contato (início da etapa F).
- Sincronizar o fork no início da etapa F, já autorizado pelo humano em 29/12/2026.

- Documentar a base legal de cada tratamento, na etapa F.
