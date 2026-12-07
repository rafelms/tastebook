# 0005. Hospedagem da API no Render

- **Data:** 07/12/2026
- **Status:** Aceita

## Contexto

O Supabase não executa aplicações Java nem contêineres, então a API Spring precisa de uma hospedagem separada. O system design apontava o Cloud Run como candidato, mas a conta de faturamento do Google Cloud no Brasil pode exigir um pré-pagamento mesmo no teste gratuito. Para as etapas do MVP o humano preferiu começar sem custo.

## Decisão

A API roda no Render, no plano gratuito, como serviço web a partir de uma imagem Docker. O banco continua no Supabase (o Postgres do Render não é usado) e as fotos no Supabase Storage.

## Consequências

- Custo zero e nenhum cartão exigido.
- O serviço desliga depois de 15 minutos sem acesso; a primeira requisição seguinte demora enquanto o Spring sobe. A API não guarda estado, então nada se perde.
- O Render não tem região em São Paulo: cada consulta ao banco (sa-east-1) atravessa até o exterior. Endpoints devem continuar evitando várias consultas por requisição.
- Memória de 512 MB no plano gratuito: a JVM precisa de limites de memória ajustados na imagem.
- No plano gratuito do Supabase, o projeto é pausado depois de cerca de uma semana sem uso do banco; os dados não são apagados.
- Como a API roda em contêiner, trocar para Cloud Run ou outra hospedagem depois muda só o deploy. Gatilhos para reavaliar: lentidão percebida pelos testadores, falta de memória ou abertura para o público.
