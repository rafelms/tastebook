# Tastebook: Documento de Requisitos de Produto (PRD)

| Campo | Valor |
|---|---|
| Produto | Tastebook, rede social de restaurantes visitados |
| Versão do documento | 1.2 |
| Data | 29 de dezembro de 2026 (versão 1.1 em 6 de dezembro e 1.0 em 1 de dezembro de 2026) |
| Responsável | João Profiro |
| Status | Rascunho com as questões de esquema decididas em 06/12/2026 e o plano das etapas A a F decidido em 29/12/2026 |
| Fontes | Plano de lançamento (8 etapas), protótipo mobile (Tastebook, paleta Brasa Moderna) e protótipo desktop (funcionalidades) |

> Observação: o plano de lançamento e o protótipo desktop ainda usam o nome provisório antigo ("Garfada"). Neste documento o nome oficial é **Tastebook** e a identidade visual válida é a **Brasa Moderna**.

---

## 1. Resumo

O Tastebook é uma rede social onde as pessoas registram os restaurantes em que comeram, dão nota para cada prato, publicam fotos dos pratos e do ambiente e acompanham o que os amigos estão comendo. Cada visita vira um pino no mapa pessoal do usuário, alimenta um ranking da comunidade e ajuda a montar o "cardápio da galera" de cada restaurante: a lista de pratos com foto e nota dada por quem já comeu lá.

O lançamento será um **site responsivo (web app instalável na tela inicial)**, primeiro no celular, com versão para computador. Apps nativos para Android e iPhone ficam para depois que houver tração.

## 2. Problema e oportunidade

- **Avaliações genéricas não ajudam a escolher o prato.** Apps de avaliação dão uma nota para o restaurante inteiro, mas a pergunta real é "o que eu peço lá?".
- **Confiança vem de quem a gente conhece.** Uma recomendação de um amigo vale mais que centenas de avaliações anônimas.
- **As pessoas gostam de lembrar e mostrar por onde comeram.** Hoje isso fica espalhado em fotos no celular, stories que somem e listas soltas em notas.

**Oportunidade:** juntar diário pessoal de comida (mapa e passaporte de sabores), rede social (feed de amigos) e guia confiável (ranking e nota por prato) num só lugar.

## 3. Objetivos e métricas de sucesso

### Objetivos do produto
1. Permitir registrar uma visita completa (restaurante, nota, pratos com nota, fotos e comentário) em menos de 1 minuto.
2. Ser o lugar onde o usuário consulta "onde já comi e o que achei".
3. Ajudar a decidir onde ir e o que pedir com base em amigos e na comunidade.

### Métricas
| Métrica | Meta inicial (sugerida) |
|---|---|
| Testadores que postam ao menos 3 visitas sem ajuda (fase de teste) | 70% dos 20 a 50 convidados |
| Pessoas ativas por semana (WAU) | Acompanhar desde o lançamento e crescer semana a semana |
| Visitas publicadas por semana | Acompanhar desde o lançamento |
| Visitas por usuário ativo por mês | 2 ou mais |
| Itens salvos em "Quero ir" por usuário | Indicador de valor de descoberta |
| Restaurantes cadastrados antes do lançamento | Cerca de 100 em Palmas-TO e região |

As metas numéricas além das que vêm do plano são sugestões e devem ser validadas.

## 4. Público-alvo e personas

**Público principal:** pessoas de 18 a 40 anos, em capitais brasileiras (lançamento em Palmas-TO e região), que comem fora com frequência e gostam de fotografar comida.

| Persona | Descrição | O que quer do Tastebook |
|---|---|---|
| **A Exploradora** (Ana) | Vai a um lugar novo toda semana, posta tudo | Registrar rápido, mostrar o mapa e o passaporte de sabores |
| **O Indeciso** (Léo) | Sai com amigos e nunca sabe onde ir | Ranking por tipo de comida e saber o melhor prato de cada lugar |
| **A Colecionadora** (Bia) | Guarda listas de lugares que quer conhecer | "Quero ir" salvo direto do feed e do ranking, visível no mapa |

## 5. Escopo

### 5.1 Dentro do MVP
- Cadastro, login (e-mail ou Google) e perfil
- Restaurantes com endereço, localização, tipo de comida e bairro
- Registrar visita: restaurante, nota geral, pratos com nota, fotos e comentário
- Feed com filtros, curtidas e "Quero ir"
- Mapa pessoal com pinos de "Já fui" e "Quero ir"
- Página do restaurante com cardápio da galera, ambiente e quem já foi
- Ranking com filtro por tipo de comida
- Perfil com estatísticas, passaporte de sabores, minhas visitas e lista "Quero ir"
- Seguir pessoas
- Comentários em posts (no protótipo aparece como "chega na próxima versão", mas o plano inclui na semana 4 do desenvolvimento)
- Versão para computador com busca e coluna lateral
- Opção de instalar na tela inicial (PWA)
- Privacidade e LGPD: política, termos, excluir conta, denunciar e bloquear

### 5.2 Fora do MVP (depois do lançamento)
- Convite de amigos e desafios do passaporte de sabores
- Destaque pago para restaurantes e plano premium
- Apps nativos Android e iPhone
- Notificações push
- Reservas, delivery ou integração com cardápios oficiais

## 6. Requisitos funcionais

Prioridade: **P0** = obrigatório no lançamento, **P1** = importante no lançamento, **P2** = pode vir depois.

### 6.1 Conta e perfil
| ID | Requisito | Prioridade |
|---|---|---|
| RF-01 | Criar conta e entrar com e-mail ou com Google | P0 |
| RF-02 | Perfil com foto (ou iniciais em círculo colorido), foto de capa opcional, nome, @usuário e cidade | P0 |
| RF-03 | Contadores de seguidores e seguindo | P0 |
| RF-04 | Seguir e deixar de seguir outras pessoas | P0 |
| RF-05 | Excluir a conta e os dados na hora, sem volta e com confirmação (LGPD). Ficam por 6 meses, em área restrita, só os registros de acesso e o conteúdo com denúncia em aberto (ADR 0009) | P0 |
| RF-06 | Bloquear usuário: desfaz o seguir dos dois lados, e nenhum vê perfil, visitas ou comentários do outro. As notas continuam na média, e a pessoa bloqueada não é avisada | P0 |

### 6.2 Feed (Início)
| ID | Requisito | Prioridade |
|---|---|---|
| RF-10 | Lista de posts de visitas em ordem cronológica, mais recente primeiro | P0 |
| RF-11 | Cada post mostra: avatar e nome do autor, "comeu em" + nome do restaurante (link para a página dele), bairro, tempo relativo ("há 2 h", "ontem"), nota geral em estrelas (1 a 5) | P0 |
| RF-12 | Galeria rolável lateralmente com fotos dos pratos e do ambiente, contador "1/3" e etiqueta com o nome do prato ou "Ambiente" | P0 |
| RF-13 | Pílulas com os pratos avaliados e a nota de cada um (0 a 10, com vírgula decimal, ex.: 9,5) | P0 |
| RF-14 | Texto do comentário do autor | P0 |
| RF-15 | Botão curtir com contador, alternável | P0 |
| RF-16 | Botão de comentários com contador e lista de comentários | P1 |
| RF-17 | Botão "Quero ir" que salva o restaurante na lista do usuário, com aviso "Salvo em Quero ir, no seu perfil" / "Removido da lista" | P0 |
| RF-18 | Filtros em chips: **Todos**, **Amigos** (pessoas que sigo), **Perto de mim** (raio de 5 km; a localização é pedida só ao tocar no filtro e nunca é guardada nem registrada em log), **Mais bem avaliados** (nota geral 5) | P0 (Perto de mim: P1) |
| RF-19 | Estado vazio: "Nada por aqui ainda." | P0 |
| RF-20 | Denunciar post ou comentário com um motivo. O conteúdo some na hora para quem denunciou, e a equipe decide num painel se oculta para todos. Não há ocultação automática por número de denúncias | P0 |

### 6.3 Registrar visita (Nova visita)
| ID | Requisito | Prioridade |
|---|---|---|
| RF-30 | Acesso pelo botão central/principal "Nova visita" e pelos botões "Registrar visita" e "+ Adicionar um prato ao cardápio" na página do restaurante (já vem com o restaurante escolhido) | P0 |
| RF-31 | Escolher o restaurante (busca por nome e bairro) na base própria. Os restaurantes vêm da importação de dados abertos validada pela equipe ou do cadastro da equipe; o usuário não cadastra | P0 |
| RF-32 | Nota geral de 1 a 5 estrelas (padrão: 4) | P0 |
| RF-33 | Lista de pratos, cada um com nome e nota de 0 a 10 (aceita vírgula ou ponto, limitada entre 0 e 10). Botão "+ Adicionar prato" e "✕" para remover. Prato sem nota pode ser salvo sem entrar na média | P0 |
| RF-34 | Ao abrir pelo "Avaliar este prato", o nome do prato já vem preenchido | P1 |
| RF-35 | Adicionar várias fotos dos pratos e do ambiente (galeria no celular, seletor de arquivos no computador), com prévia em miniatura. Até 3 fotos por prato e 10 por visita, somando pratos e ambiente (ADR 0007) | P0 |
| RF-36 | Comentário livre ("Como foi a experiência?"). Se vazio, salvar como "Visita registrada." | P0 |
| RF-37 | Ao publicar: o post aparece no topo do feed, o restaurante vira "Já fui" e ganha pino no mapa, e aparece o aviso "Visita publicada e pino adicionado ao mapa!" | P0 |
| RF-38 | Ao publicar, cada prato avaliado entra no cardápio da galera: se já existe (comparação sem diferenciar maiúsculas), a nota entra na média e a contagem de avaliações sobe; se não existe, é criado com o usuário como "adicionado por" e a foto correspondente, se houver | P0 |
| RF-39 | Limite de envios por usuário para evitar spam | P0 |

### 6.4 Meu mapa
| ID | Requisito | Prioridade |
|---|---|---|
| RF-50 | Mapa com um pino por restaurante do usuário. Pino **laranja brasa** = Já fui. Pino **mostarda** = Quero ir | P0 |
| RF-51 | Filtros: **Todos**, **Já fui**, **Quero ir** | P0 |
| RF-52 | Tocar no pino abre um cartão com foto, nome, tipo de comida, bairro, status ("Você já foi" / "Na sua lista"), nota média e botão "Ver" | P0 |
| RF-53 | Pinos acessíveis por teclado (Enter ou espaço abre o cartão) | P1 |
| RF-54 | Mapa do app com MapLibre e mapas abertos do OpenStreetMap; botão "Abrir no Google Maps" na página do restaurante, por link, sem chave (ADR 0008) | P0 |

### 6.5 Página do restaurante
| ID | Requisito | Prioridade |
|---|---|---|
| RF-60 | Topo com a foto de capa escolhida pela equipe, ou uma foto de ambiente quando não houver, e botão voltar (volta para a tela de origem) | P0 |
| RF-61 | Nome, tipo de comida, bairro | P0 |
| RF-62 | Nota média em destaque (0 a 10), estrelas equivalentes (nota ÷ 2, arredondada), total de avaliações e posição no ranking geral (#N) | P0 |
| RF-63 | Selo de confiança "✓ Notas verificadas pela comunidade": fora por agora (decisão S7 de 06/12/2026) | Fora do MVP |
| RF-64 | Botões "Registrar visita" e "Quero ir" / "Na lista ✓" | P0 |
| RF-65 | **Cardápio da galera:** pratos ordenados pela nota, cada um com foto, nome, número de avaliações, "adicionado por", barra de nota e nota. Tocar expande avaliações individuais (autor, nota, comentário) e o botão "Avaliar este prato" | P0 |
| RF-66 | Botão "+ Adicionar um prato ao cardápio" | P0 |
| RF-67 | Seção **Ambiente** com fotos da galera | P0 |
| RF-68 | Seção **Quem já foi** com as visitas (autor, estrelas, comentário). Vazio: "Seja o primeiro dos seus amigos a ir." | P0 |

### 6.6 Ranking
| ID | Requisito | Prioridade |
|---|---|---|
| RF-70 | Lista dos restaurantes mais bem avaliados pela comunidade, do maior para o menor, por cidade. O padrão é a cidade do perfil, ou Palmas se ela ainda não tiver restaurantes. A busca de restaurantes segue a mesma regra | P0 |
| RF-71 | Filtro por tipo de comida em chips ("Todas as comidas" + tipos em ordem alfabética, com "Outros" por último) | P0 |
| RF-72 | Cada item: posição (top 3 em destaque), foto do prato destaque, nome, tipo, bairro, nº de avaliações, "Destaque: <melhor prato>", nota | P0 |
| RF-73 | Nota explicada na tela: "Nota calculada pela média das avaliações de cada prato." | P0 |
| RF-74 | Vazio: "Nenhum restaurante desse tipo ainda." | P0 |
| RF-75 | Filtros extras (bairro, preço, perto de mim) | P2 |

### 6.7 Perfil
| ID | Requisito | Prioridade |
|---|---|---|
| RF-80 | Cabeçalho com avatar, nome, @usuário, cidade, seguidores e seguindo | P0 |
| RF-81 | Estatísticas: lugares visitados, cozinhas diferentes, posts | P0 |
| RF-82 | **Passaporte de sabores:** selos por tipo de cozinha (Japonesa, Italiana, Nordestina, Mexicana, Árabe, Vegana, Brasileira, Chinesa), apagados até o usuário visitar um lugar daquele tipo, com contador "X de 8" | P0 |
| RF-83 | Abas **Minhas visitas (N)**, em grade de 3 colunas com atalho "Ver no mapa", e **Quero ir (N)**, com lista, botão "Ver" e "✕" para remover | P0 |
| RF-84 | Vazio do Quero ir: "Sua lista está vazia. Toque em "Quero ir" em qualquer post ou restaurante." | P0 |
| RF-85 | Perfil de outras pessoas com botão Seguir | P0 |

### 6.8 Versão para computador
| ID | Requisito | Prioridade |
|---|---|---|
| RF-90 | Layout em 3 colunas: menu lateral à esquerda (Início, Meu mapa, Ranking, Perfil, botão "Nova visita", cartão do usuário), conteúdo no centro e coluna lateral à direita | P1 |
| RF-91 | Busca no topo: "Buscar restaurante, prato ou pessoa" | P1 |
| RF-92 | Coluna lateral com **Top 5 da semana** (+ "Ver ranking completo"), **Seu Quero ir** (até 4 itens) e **Quem seguir** (sugestões com botão Seguir/Seguindo) | P1 |
| RF-93 | Fotos escolhidas pelo seletor de arquivos ("Clique para escolher as fotos no computador") | P1 |

### 6.9 Navegação
- **Celular:** barra inferior com Início, Mapa, Ranking, Perfil e ação de Nova visita em destaque (laranja brasa).
- **Computador:** menu lateral fixo, conforme RF-90.
- A página do restaurante abre por cima e o botão voltar retorna à aba de origem.

## 7. Regras de negócio

1. **Duas escalas de nota:** a visita tem nota geral de **1 a 5 estrelas**; cada prato tem nota de **0 a 10** (uma casa decimal, exibida com vírgula).
2. **Nota do restaurante** = média ponderada das notas dos pratos pelo número de avaliações de cada prato. Pratos sem nota não entram.
3. **Ranking** ordena pela nota do restaurante. O prato destaque é o de maior nota.
4. **Nota de um prato** = média de todas as avaliações dele, arredondada em uma casa decimal.
5. **Pratos são do restaurante**, criados por quem avaliou primeiro ("adicionado por"). Nome repetido (sem diferenciar maiúsculas) soma ao prato existente.
6. **"Já fui"** é marcado automaticamente ao publicar uma visita. **"Quero ir"** é manual e independente.
7. **Passaporte de sabores** conta os tipos de cozinha distintos entre os restaurantes visitados.
8. **Mínimo para o ranking:** o restaurante só entra no ranking com 5 avaliações de prato ou mais. O número é parâmetro da consulta, não do esquema (S4).
9. **Top 5 da semana:** média das avaliações de prato feitas nos últimos 7 dias, com mínimo de 3 avaliações (S5).
10. **Escalas mantidas:** visita de 1 a 5 estrelas; prato de 0 a 10 com uma casa decimal, guardado em décimos inteiros (0 a 100) (S6).
11. **Editar e apagar visita** é permitido ao autor. Médias e ranking se ajustam sozinhos porque são calculados na leitura (S3).
12. **Todos os perfis são públicos** no MVP (S2).
13. **Restaurantes** vêm da importação de dados abertos (Overture Maps) ou do cadastro da equipe. Nenhum importado aparece antes de a equipe validar no painel, e o descartado não volta numa nova importação (ADR 0006, que substitui a S1).
14. **Tipos de comida** fora do passaporte também existem (Hambúrguer, Pizza, Churrasco, Frutos do mar, Café, Bar, Doces e sorvetes, Lanches e Outros). O passaporte continua com os 8 tipos da RF-82.

## 8. Modelo de dados (visão inicial)

| Entidade | Campos principais |
|---|---|
| **Pessoa** | id, nome, @usuário, foto, cidade, criado em |
| **Seguir** | seguidor_id, seguido_id, criado em |
| **Restaurante** | id, nome, endereço, bairro, CEP (8 dígitos; obrigatório no cadastro manual), cidade, latitude, longitude, tipo de comida, id do provedor de mapa |
| **Prato** | id, restaurante_id, nome, foto principal, adicionado_por, nota média, nº de avaliações |
| **Visita** | id, pessoa_id, restaurante_id, nota geral (1 a 5), comentário, criada em |
| **Avaliação de prato** | id, visita_id, prato_id, nota (0 a 10) |
| **Foto** | id, visita_id, prato_id (opcional), tipo (prato ou ambiente), URL |
| **Curtida** | pessoa_id, visita_id |
| **Comentário** | id, pessoa_id, visita_id, texto, criado em |
| **Quero ir** | pessoa_id, restaurante_id, criado em |
| **Denúncia** | id, quem denunciou, alvo (post, comentário, pessoa), motivo, status |
| **Bloqueio** | pessoa_id, bloqueado_id |

Regras de acesso: qualquer pessoa logada lê posts, restaurantes e pratos; só o autor edita ou apaga a própria visita, fotos e comentários; dados de conta só o dono vê. Essas regras são aplicadas na API Spring; no banco, o RLS fica ligado sem políticas só para fechar o acesso direto pelo Supabase (ver `docs/arquitetura/system-design.md`).

O esquema detalhado está em `docs/arquitetura/modelo-de-dados.md`.

## 9. Requisitos não funcionais

| Tema | Requisito |
|---|---|
| Plataforma | Site responsivo, mobile first, instalável na tela inicial (PWA). Funciona nos navegadores atuais de Android, iPhone e computador |
| Desempenho | Feed carrega em até 2 s no 4G. Fotos comprimidas e redimensionadas no envio, com carregamento sob demanda |
| Acessibilidade | Contraste AA, alvos de toque de pelo menos 44 px, rótulos em botões de ícone, navegação por teclado no computador |
| Tema | Claro e escuro, seguindo a preferência do sistema |
| Idioma | Português do Brasil. Datas em tempo relativo, decimais com vírgula |
| Segurança | Login gerenciado (Supabase Auth), acesso por linha, HTTPS, limite de envios. Backup fica como tarefa futura (decisão de 29/12/2026) |
| Privacidade (LGPD) | Política de privacidade e termos de uso publicados, exclusão de conta e dados, consentimento para localização |
| Moderação | Denunciar post e comentário, bloquear usuário, filtro de nudez no aparelho e regras para fotos nos termos de uso. A moderação automática no servidor é obrigatória antes de abrir ao público |
| Medição | Cadastros, visitas publicadas, curtidas, quero ir e seguir, calculados do próprio banco num painel da equipe, sem ferramenta de terceiros nem cookies de medição |

## 10. Identidade visual: Brasa Moderna

### Paleta
| Cor | Hex | Uso |
|---|---|---|
| Laranja brasa | `#E85D2F` | Ações principais, botões, pino "Já fui", aba ativa. **Cerca de 10% da tela** |
| Carvão | `#1F1B18` | Texto principal; fundo no tema escuro |
| Creme | `#F6EFE6` | Fundo no tema claro; texto no tema escuro |
| Mostarda | `#F2B33D` | Estrelas, destaques, pino "Quero ir", top 3 do ranking |
| Sálvia | `#6B8F71` | Notas dos pratos e selos de confiança ("Notas verificadas") |

Cores de apoio usadas no protótipo: cartão `#FBF7F1` (escuro `#2A2521`), texto secundário `#6E6259` (escuro `#B3A89C`), linhas `#E8DDCF` (escuro `#3A332D`), sálvia para texto `#4F7356` (escuro `#9DBFA2`).

**Regra:** não usar azul como cor dominante. As cores de avatar e selos ficam dentro da paleta.

### Tipografia
- Títulos e logotipo: **Baloo 2** (600 e 800)
- Texto: **Nunito Sans** (400, 600 e 800)

### Tom de voz
Próximo, simples, em segunda pessoa ("Cada pino é um lugar onde você já comeu", "Conte onde você comeu e o que achou de cada prato").

## 11. Arquitetura e custos

| Peça | Escolha | Custo inicial | Quando crescer |
|---|---|---|---|
| Código | GitHub | grátis | grátis |
| API | Spring Boot (monolito modular) em contêiner, ver `docs/arquitetura/system-design.md` | a definir | a definir |
| Hospedagem do web | Vercel (publica a cada mudança) | grátis (uso não comercial) | cerca de US$ 20/mês |
| Banco, login e fotos | Supabase | grátis | cerca de US$ 25/mês |
| Mapa | MapLibre com mapas abertos do OpenStreetMap | grátis | a definir |
| Dados de restaurantes | Overture Maps (dados abertos) | grátis | grátis |
| Domínio | .com.br ou .app | cerca de R$ 40/ano | igual |

Valores aproximados vindos do plano, a conferir. O plano gratuito da Vercel é para uso não comercial: ao começar a ganhar dinheiro, migrar para o pago.

## 12. Roadmap

| Etapa | Duração | Entrega (pronto quando) |
|---|---|---|
| 1. Nome e domínio | 1 a 3 dias | Domínio registrado e @ do Tastebook reservado no Instagram e TikTok, após consulta de marca no INPI |
| 2. Contas e ferramentas | 1 dia | GitHub, Vercel, Supabase, chave de mapa e e-mail de contato criados |
| 3. Estrutura dos dados | 2 a 3 dias | Banco pronto, dá para cadastrar uma visita completa pelo painel |
| 4. Construir o site | 4 a 6 semanas | Pessoa nova cria conta, posta visita com fotos e vê no mapa, feed e ranking |
| 5. Regras, segurança e LGPD | 3 a 5 dias | Textos legais publicados, denúncia funcionando, exclusão de conta |
| 6. Teste com amigos | 2 semanas | 20 a 50 testadores postam sem ajuda, erros principais corrigidos |
| 7. Lançamento | 1 semana | Site no domínio, no Google e com as primeiras pessoas de fora postando |
| 8. Depois do lançamento | contínuo | Ativos por semana medidos e lista de melhorias priorizada |

**Prazo total estimado:** 8 a 12 semanas.

### Detalhe da etapa 4 (construção)
| Semana | Entrega |
|---|---|
| 1 | Cadastro, login com e-mail ou Google e perfil |
| 2 | Restaurantes e mapa com pinos |
| 3 | Nova visita com fotos e notas por prato |
| 4 | Feed, seguir amigos, curtir e comentar |
| 5 | Ranking com filtros e cardápio da galera |
| 6 | Acabamento no celular e opção de instalar na tela inicial |

### Depois do lançamento
- Convite de amigos e desafios do passaporte de sabores
- Destaque pago para restaurantes e plano premium
- Apps Android e iPhone quando houver tração

## 13. Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Rede vazia no começo (sem posts, sem restaurantes) | Cadastrar cerca de 100 restaurantes antes de abrir, teste fechado com amigos, mapa e passaporte com valor individual mesmo sem amigos |
| Nome "Tastebook" indisponível como marca ou domínio | Consultar INPI e registradores antes de investir em identidade |
| Fotos impróprias ou spam | Denúncia, bloqueio, limite de envios, regras de fotos nos termos |
| Notas manipuladas (dono avaliando o próprio restaurante) | Mínimo de avaliações para ranking, peso de contas antigas, critério do selo de confiança |
| Custos de mapa e armazenamento de fotos | Compressão de imagens, monitorar cotas dos planos gratuitos |
| Pratos duplicados com nomes parecidos ("Lamen" e "Lámen") | Sugestão automática de prato existente ao digitar |

## 14. Questões em aberto e decisões

| # | Questão | Situação |
|---|---|---|
| 1 | Marca e domínio: "Tastebook" está livre no INPI e em .com.br / .app? | Em aberto, não verificado |
| 2 | Base de restaurantes | Revisto em 29/12/2026: base própria, com importação do Overture Maps validada pela equipe, mais o cadastro manual (ADR 0006) |
| 3 | Perfil privado | Decidido em 06/12/2026: não há perfil privado no MVP |
| 4 | Selo "Notas verificadas pela comunidade" | Decidido em 06/12/2026: fora por agora |
| 5 | Ranking e Top 5 da semana | Decidido em 06/12/2026: mínimo de 5 avaliações; Top 5 usa os últimos 7 dias com mínimo de 3 |
| 6 | Escalas de nota | Decidido em 06/12/2026: mantidas (1 a 5 estrelas e 0 a 10 por prato) |
| 7 | Editar e apagar visita | Decidido em 06/12/2026: permitido; médias calculadas na leitura |
| 8 | Cidade de lançamento | Decidido em 06/12/2026: Palmas-TO e região. Ranking e busca por cidade, para expandir depois (29/12/2026) |
| 9 | Responsável pelos dados e e-mail de contato na política de privacidade | Em aberto, a definir no início da etapa F |
| 10 | Idade mínima e verificação de idade | Teste fechado só com convidados adultos. A regra para o público é pendência jurídica obrigatória antes do lançamento |
| 11 | Moderação automática de fotos | Adiada em 29/12/2026; obrigatória antes de abrir ao público |

## 15. Critérios de aceite do MVP

- [ ] Uma pessoa nova cria conta com e-mail ou Google e completa o perfil
- [ ] Publica uma visita com restaurante, nota geral, ao menos 1 prato com nota, fotos e comentário em menos de 1 minuto
- [ ] A visita aparece no feed dos seguidores, gera pino laranja no mapa e atualiza o cardápio da galera e o ranking
- [ ] Salva e remove restaurantes do "Quero ir" pelo feed, página do restaurante e perfil, com pinos mostarda no mapa
- [ ] Curte, comenta e segue outras pessoas
- [ ] Ranking filtra por tipo de comida
- [ ] Passaporte de sabores acende os selos conforme as visitas
- [ ] Funciona no celular e no computador, nos temas claro e escuro
- [ ] Pode excluir a conta, denunciar posts e bloquear pessoas
- [ ] Política de privacidade e termos de uso publicados

---

*Documento gerado a partir do plano de lançamento e dos protótipos do Tastebook. Prazos e custos são estimativas.*
