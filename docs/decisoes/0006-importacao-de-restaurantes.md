# 0006. Importação de restaurantes por dados abertos

- **Data:** 29/12/2026
- **Status:** Aceita. Substitui a S1 da [ADR 0002](0002-decisoes-de-produto-2026-12-06.md)

## Contexto

A S1 previa cadastro só manual, pela equipe. O humano quer que os restaurantes de Palmas-TO entrem de forma automática, e o app deve se expandir para outras cidades.

| Fonte | Conclusão |
|---|---|
| Google Places | As [regras de uso](https://developers.google.com/maps/documentation/places/web-service/policies) permitem guardar o `place_id` sem prazo e as coordenadas por até 30 dias. Nome e endereço, em geral, não podem ser guardados, então não serve para formar a base própria |
| OpenStreetMap | 96 locais em Palmas, 68 com nome (medido em 29/12/2026) |
| Overture Maps | 1.303 locais de comida e bebida na região de Palmas, 617 com confiança de 0,7 ou mais, 334 deles classificados como restaurante (versão 2026-12-16.0) |

Os 1.303 registros do Overture vêm de Meta (1.163), Foursquare (115), AllThePlaces (20) e Microsoft (5), com licenças CDLA-Permissive-2.0, Apache-2.0 e CC0-1.0.

## Decisão

- Importar do Overture Maps, com confiança de 0,7 ou mais, incluindo bares, cafés e sorveterias.
- Nenhum importado aparece no app antes de um `ADMIN` validar no painel, onde corrige bairro e tipo de comida e aprova ou descarta vários de uma vez.
- O descartado não volta numa nova importação.
- O cadastro manual pela equipe continua, para correções e para o que faltar.
- Novos tipos de comida, fora do passaporte: Hambúrguer, Pizza, Churrasco, Frutos do mar, Café, Bar, Doces e sorvetes, Lanches e Outros.

## Consequências

- A base não traz bairro, erra o tipo de comida em alguns casos e não informa se o lugar fechou: a validação humana é parte do processo.
- Os termos das licenças (atribuição e aviso) precisam ser conferidos na tarefa de importação, antes de publicar os dados.
- O check de `restaurants.map_provider` só aceita `mapbox` e `google`. Na B8 a origem ficou em `restaurant_candidates` (V11), e `restaurants` não mudou.

## Estado na B8 (29/12/2026)

- A importação é feita pelo script em `ferramentas/importacao`, fora da API, e a API só recebe o lote como candidatos (`pending`). Nada aparece no app antes da validação da equipe na B9.
- O script cobre só o município de Palmas: 610 candidatos na release 2026-12-16.0, com a regra de bairro e a tabela de conversão em [etapa B](../../desenvolvimento/fases/etapa-b-nucleo-do-mvp.md).
- Fontes e licenças: Meta (CDLA-Permissive-2.0) e Microsoft (CDLA-Permissive-2.0), Foursquare (Apache-2.0) e AllThePlaces (CC0-1.0), como indicado no Contexto.
- A página "Fontes dos dados" do site é do front e precisa estar no ar antes da primeira aprovação de candidato, na B9. Ela precisa cumprir:
  - CDLA-Permissive-2.0 (Meta e Microsoft), item 2.1: disponibilizar o texto do acordo junto dos dados compartilhados ([texto oficial](https://cdla.dev/permissive-2-0/)).
  - Foursquare (Apache-2.0): dar cópia da licença, avisar de forma visível que os dados foram alterados e manter a atribuição, com o conteúdo integral do NOTICE.txt ([NOTICE oficial](https://opensource.foursquare.com/places-notice-txt/)). Para dados distribuídos por API, o Foursquare recomenda pôr esse conteúdo também na documentação da API; a decisão fica para a B9.
  - CC0-1.0 (AllThePlaces): não exige atribuição; a fonte é citada mesmo assim.
- Os requisitos foram conferidos nas páginas oficiais em 29/12/2026.

## Estado na B9 (29/12/2026)

- Candidato é validado pela equipe em lote (aprovar, descartar, restaurar e corrigir bairro e tipo), com as regras de [etapa B](../../desenvolvimento/fases/etapa-b-nucleo-do-mvp.md#contrato-da-b9). Aprovar cria o restaurante ativo e liga o candidato a ele por `restaurant_id` (V12).
- CEP obrigatório no cadastro manual, decisão do humano. No banco continua opcional, porque há restaurantes sem CEP em produção; a intenção é torná-lo obrigatório no banco quando o banco de produção for recriado.
- Os avisos de repetido não bloqueiam a aprovação, exceto o que tem o mesmo nome, endereço e cidade de restaurante existente.
- Atribuição do Foursquare no OpenAPI: o texto do NOTICE.txt, copiado da página oficial (https://opensource.foursquare.com/places-notice-txt/), está na descrição da API, com a nota de que os dados foram alterados em 29/12/2026 e o link da licença Apache-2.0. O OpenAPI continua desligado em produção; o público vê o mesmo texto na página "Fontes dos dados" do front.
