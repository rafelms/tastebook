# 0007. Fotos: armazenamento, limites e moderação

- **Data:** 29/12/2026
- **Status:** Aceita

## Decisão

| Tema | Decisão |
|---|---|
| Armazenamento | Supabase Storage. O arquivo nunca fica no banco, que guarda só o caminho. O acesso fica isolado num só ponto do código, para permitir a troca de fornecedor |
| Quantidade | Até 3 fotos por prato e 10 por visita, somando pratos e ambiente |
| Tamanho | O app aceita originais de até 25 MB, reduz para 1600 px no lado maior (cerca de 350 KB) e gera uma miniatura de 400 px. A API recusa arquivo acima de 2 MB |
| Perfil e restaurante | Foto de perfil, capa do perfil e capa do restaurante. A do restaurante é escolhida pela equipe; sem escolha, usa uma foto de ambiente |
| Código escondido e localização | A API recria cada foto do zero antes de aceitá-la, o que descarta o EXIF e qualquer conteúdo que não seja imagem. Substitui o antivírus |
| Moderação por enquanto | A foto aparece na hora, com filtro gratuito de nudez no aparelho, denúncia e remoção pela equipe |
| Moderação por IA no servidor | Adiada. Obrigatória antes de abrir ao público |

## A fechar no contrato da etapa D

- **Formato:** o ImageIO do JDK 21 não lê nem grava WebP. Proposta: o app sempre envia JPEG; aceitar WebP exigiria outra biblioteca, conferida na imagem Alpine.
- **Miniatura:** também vem do cliente, então a API a recria ou a gera a partir da foto já recriada.
- **Dimensões:** limite em pixels aceito pela API, porque 2 MB de arquivo não limitam a memória usada ao decodificar.

## Motivos

- O humano preferiu não acrescentar outra plataforma agora. O Cloudflare R2 foi avaliado e fica como opção se o espaço faltar.
- Um antivírus como o ClamAV costuma pedir mais de 1 GB de memória, e o servidor tem 512 MB.

## Consequências

- O plano gratuito tem cerca de 1 GB de espaço e 5 GB de tráfego por mês (valores de fontes de terceiros, a conferir na etapa D). Uma visita com 10 fotos ocupa cerca de 4 MB, então cabem perto de 250 visitas cheias.
- O filtro no aparelho pode ser burlado e não detecta violência nem discriminação.
- Recriar a foto consome memória: dimensões são conferidas antes de decodificar, e o consumo é medido antes de fechar a tarefa.
- Sem análise no servidor, não há processamento em segundo plano nas fotos. Quando a moderação por IA entrar, a execução assíncrona volta ao humano.
