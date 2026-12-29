# Importação de candidatos do Overture

Gera, a partir do [Overture Maps](https://overturemaps.org/), o arquivo com os restaurantes de Palmas-TO que entram como **candidatos**. Eles só aparecem no app depois que a equipe valida no painel (ADR 0006). O script roda na máquina de quem prepara a importação. Ele não chama a API e não usa credencial.

## Uso

```bash
cd ferramentas/importacao
python3 -m venv .venv
.venv/bin/pip install -r requirements.txt
.venv/bin/python importar.py --release 2026-12-16.0
```

- `--release` é obrigatório, no formato `AAAA-MM-DD.N`. A versão da B8 é `2026-12-16.0`.
- `--fonte` troca o S3 do Overture por um Parquet local, para testes ou para rodar sem rede.
- `--saida` escolhe o arquivo. O padrão é `saida/candidatos-palmas-<release>.json`.

O script lê o S3 público do Overture (região `us-west-2`) com o DuckDB, filtra o retângulo de Palmas e imprime as contagens. O arquivo de saída fica em `saida/`, que não vai ao Git. Ele tem `release`, `geradoEm` e `items`, e cada item já tem o formato do corpo de `POST /api/admin/restaurant-candidates`. O painel envia `items` em lotes de até 25.

## O que o script faz

1. Lê os locais do Overture dentro do retângulo de Palmas (longitude de -48,45 a -48,20 e latitude de -10,42 a -10,05). O retângulo sozinho pega registros de outros municípios; o filtro por nome sozinho pegaria a Palmas do Paraná. Por isso os dois juntos.
2. Mantém locais de comida e bebida (`food_and_drink` ou `restaurant` na taxonomia) com confiança de 0,7 ou mais. Inclui bares, cafés e sorveterias.
3. Mantém só o município de Palmas: localidade "Palmas" (com ou sem ", TO"), vazia ou "Plano Diretor Sul", com região TO, BR-TO ou vazia. Qualquer outro município fica de fora.
4. Fica de fora o local cujo endereço cita Luzimangues, mesmo que declare Palmas. Luzimangues é distrito de Porto Nacional.
5. Converte a categoria principal do Overture em um dos 17 tipos de comida. Categoria sem correspondência vira "Outros".
6. Monta cada item só com os campos do contrato da API: origem, id na origem, nome, cidade (`1721000`), tipo, latitude, longitude, confiança, endereço, bairro e CEP. Telefone, e-mail, sites e redes não entram.

### Regra do bairro

- Quadra com Sul no endereço → "Plano Diretor Sul"; com Norte → "Plano Diretor Norte". Aceita a quadra sem espaço ("308sul") e trata o "\n" literal como espaço.
- Siglas antigas: ARSE, ARSO, ACSE, ACSO, ASR SE, ACSU SE, ACSU SO, ACSV SE e ACSV SO são Sul; ARNE, ARNO, ACNE, ACNO, ASR NE, ACSU NE, ACSU NO, ACSV NE e ACSV NO são Norte. ACSU ou ACSV sem SE, SO, NE ou NO não indicam nada.
- Taquaralto, Aureny e Taquaruçu entram com o próprio nome. Graciosa, sozinha ou como "Praia da Graciosa", vira "Praia da Graciosa".
- Nome de bairro logo depois de avenida, av, rua ou "saída pra/para" não conta: "Avenida Taquaruçu" fica sem bairro.
- "Plano Diretor Sul" ou "Plano Diretor Norte" escrito por extenso vale como sugestão quando nada mais foi reconhecido. Se houver um bairro com nome, ele prevalece.
- Sem nada reconhecível, ou com dois bairros diferentes no mesmo endereço (Sul e Norte, ou Sul e um nome, por exemplo), o bairro fica vazio. Nada é deduzido por coordenada, nome de shopping ou avenida. "Av. NS-02" e "Av. LO-05" não indicam Sul nem Norte.
- O endereço não é reescrito: quadra, lote e QI continuam como vieram.

### Regra do CEP

- Vem de `addresses[1].postcode`. Tira espaço, ponto e hífen; fica se sobrarem exatamente 8 dígitos, na faixa 77 e diferentes de `77000000`. Senão, o CEP fica vazio. `77000-000` conta como vazio.
- Por isso o CEP de "77026 005" ou "77.001-128" entra, sem mudar o filtro.

## Tabela de conversão

A tabela está em `candidatos.py`, em `CATEGORIA_PARA_TIPO`, e é a mesma do contrato da B8 em [etapa B](../../desenvolvimento/fases/etapa-b-nucleo-do-mvp.md). Se a tabela mudar, os dois precisam mudar juntos.

## Números da release 2026-12-16.0

| Medida | Quantidade |
|---|---|
| Locais de comida no retângulo | 1.303 |
| Com confiança de 0,7 ou mais | 617 |
| Desses, sem endereço | 20 |
| Município de Palmas (itens gerados) | 610 |
| Itens com bairro Plano Diretor Sul | 318 |
| Itens com bairro Plano Diretor Norte | 132 |
| Itens com Praia da Graciosa, Taquaralto ou Aureny | 13 |
| Itens sem bairro (sem nada reconhecível, ou com dois bairros diferentes) | 147 |
| Entre os 610, com algum valor de CEP | 588 |
| Entre os 610, com 8 dígitos (depois de tirar os separadores) | 583 |
| Entre os 610, CEP genérico (`77000000`, com ou sem hífen) | 9 |
| Entre os 610, CEP utilizável (8 dígitos, faixa 77, não genérico) | 574 |
| Dos 610, sem localidade declarada (ficam dentro) | 12 |
| Dos 610, com localidade "Plano Diretor Sul" (ficam dentro) | 1 |
| Outros municípios ou Luzimangues (ficam fora) | 7 |
| Sem taxonomia no retângulo, com confiança de 0,7 ou mais (ficam fora) | 112 |

Os 610 são o total do município de Palmas com confiança de 0,7 ou mais. A diferença para os 617 são os 7 de outros municípios.

## Limites conhecidos

- Um local de outro município que se declare "Palmas", e cujo endereço não cite Luzimangues, passa pelo filtro. A validação da equipe no painel cobre esse caso.
- Locais sem taxonomia não entram, mesmo que sejam restaurantes. São 112 no retângulo com confiança de 0,7 ou mais.
- A importação cobre só o município de Palmas. Registros de Luzimangues, distrito de Porto Nacional, ficam fora.
- Há 11 pares de locais com o mesmo nome e endereço entre os 610 (contagem do QA). Na aprovação, o segundo de cada par dá `duplicate`, e a equipe o descarta.

## Testes

Os testes das regras (conversão de categorias, município, bairro, textos, limites da API e tamanho dos itens) rodam sem o DuckDB:

```bash
cd ferramentas/importacao
python3 -m unittest discover -s tests -t .
```

A CI do repositório roda só Maven; estes testes rodam localmente.
