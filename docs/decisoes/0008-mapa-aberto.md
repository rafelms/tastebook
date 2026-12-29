# 0008. Mapa aberto e link para o Google Maps

- **Data:** 29/12/2026
- **Status:** Aceita

## Contexto

O PRD previa Mapbox ou Google Maps. O Google tem cota gratuita, mas exige conta de faturamento.

## Decisão

- Os pinos do app usam MapLibre com mapas abertos do OpenStreetMap.
- A página do restaurante tem o botão "Abrir no Google Maps", por [Maps URLs](https://developers.google.com/maps/documentation/urls/get-started), que não exige chave nem conta.

## Consequências

- Sem cartão e sem risco de cobrança.
- O servidor dos mapas e a atribuição obrigatória ao OpenStreetMap são definidos no plano da etapa E.
