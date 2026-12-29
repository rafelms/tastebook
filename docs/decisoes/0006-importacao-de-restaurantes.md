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
- O check de `restaurants.map_provider` só aceita `mapbox` e `google`; guardar a origem Overture exige migração.
