# 0002. Decisões de produto que afetam o esquema

- **Data:** 06/12/2026
- **Status:** Aceita. A S1 foi substituída pela [ADR 0006](0006-importacao-de-restaurantes.md) em 29/12/2026

## Decisões

| Id | Questão do PRD | Decisão |
|---|---|---|
| S1 | Base de restaurantes | Base própria, cadastrada só pela equipe; vínculo com Google Maps preparado para o futuro |
| S2 | Perfil privado | Não há; todos os perfis são públicos no MVP |
| S3 | Editar e apagar visita | Permitido; médias calculadas na leitura |
| S4 | Mínimo para o ranking | 5 avaliações de prato, como parâmetro da consulta |
| S5 | Top 5 da semana | Média das avaliações dos últimos 7 dias, mínimo de 3 |
| S6 | Escalas de nota | Mantidas: visita 1 a 5 estrelas, prato 0 a 10 com uma casa (guardado em décimos) |
| S7 | Selo verificado | Fora por agora |
| Q8 | Cidade de lançamento | Palmas-TO e região |

## Consequências

O PRD (`docs/produto/prd.md`, versão 1.1) e o modelo de dados já refletem essas decisões.
