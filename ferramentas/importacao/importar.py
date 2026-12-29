import argparse
import re
import json
import os
import sys
from collections import Counter
from datetime import datetime, timezone

import duckdb

import candidatos

FONTE_S3 = "s3://overturemaps-us-west-2/release/{release}/theme=places/type=place/*"
SAIDA_PADRAO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "saida")

CONSULTA = """
select id,
       names.primary as nome,
       addresses[1].freeform as endereco,
       addresses[1].postcode as cep,
       addresses[1].locality as localidade,
       addresses[1].region as uf,
       taxonomy.primary as categoria,
       confidence as confianca,
       bbox.xmin as xmin, bbox.ymin as ymin, bbox.xmax as xmax, bbox.ymax as ymax
from read_parquet(?, hive_partitioning=1)
where bbox.xmin between ? and ?
  and bbox.ymin between ? and ?
  and (list_contains(taxonomy.hierarchy, 'food_and_drink') or list_contains(taxonomy.hierarchy, 'restaurant'))
"""


CONSULTA_SEM_TAXONOMIA = """
select count(*)
from read_parquet(?, hive_partitioning=1)
where bbox.xmin between ? and ?
  and bbox.ymin between ? and ?
  and taxonomy.primary is null
  and confidence >= ?
"""


def _conexao(fonte):
    con = duckdb.connect()
    if fonte.startswith("s3://"):
        con.execute("install httpfs; load httpfs; set s3_region='us-west-2'")
    return con


def _parametros_do_retangulo(fonte):
    xmin = candidatos.BBOX_PALMAS["xmin"]
    ymin = candidatos.BBOX_PALMAS["ymin"]
    return [fonte, xmin[0], xmin[1], ymin[0], ymin[1]]


def carregar(fonte):
    con = _conexao(fonte)
    cursor = con.execute(CONSULTA, _parametros_do_retangulo(fonte))
    colunas = [coluna[0] for coluna in cursor.description]
    return [dict(zip(colunas, linha)) for linha in cursor.fetchall()]


def contar_sem_taxonomia(fonte):
    con = _conexao(fonte)
    parametros = _parametros_do_retangulo(fonte) + [candidatos.CONFIANCA_MINIMA]
    return con.execute(CONSULTA_SEM_TAXONOMIA, parametros).fetchone()[0]


def estatisticas(linhas):
    com_comida = linhas
    confiaveis = [l for l in linhas if l["confianca"] is not None and l["confianca"] >= candidatos.CONFIANCA_MINIMA]
    palmas = [l for l in confiaveis if candidatos.esta_no_escopo(l)]
    return {
        "comida_no_retangulo": len(com_comida),
        "confianca_0_7_ou_mais": len(confiaveis),
        "sem_endereco_entre_confiaveis": sum(1 for l in confiaveis if not l["endereco"]),
        "com_bairro_sugerido_entre_confiaveis": sum(
            1 for l in confiaveis if candidatos.bairro_sugerido(l["endereco"])),
        "municipio_palmas": len(palmas),
        "sem_municipio_identificado": sum(1 for l in confiaveis if not l["localidade"]),
        "fora_de_palmas_incluindo_sem_municipio": len(confiaveis) - len(palmas),
        "cep_com_algum_valor_entre_os_de_palmas": sum(1 for l in palmas if l["cep"] not in (None, "")),
        "cep_utilizavel_entre_os_de_palmas": sum(1 for l in palmas if candidatos.cep_aceito(l["cep"])),
        "cep_oito_digitos_entre_os_de_palmas": sum(1 for l in palmas if l["cep"] and len(re.sub(r"[\s.\-]", "", l["cep"])) == 8 and re.sub(r"[\s.\-]", "", l["cep"]).isdigit()),
        "cep_generico_entre_os_de_palmas": sum(1 for l in palmas if l["cep"] and re.sub(r"[\s.\-]", "", l["cep"]) == candidatos.CEP_GENERICO),
    }


def montar_itens(linhas):
    itens = []
    descartados = Counter()
    for linha in linhas:
        item = candidatos.item_do_lote(linha)
        if item is None:
            descartados["nome_ou_id_invalido_ou_coordenada"] += 1
        else:
            itens.append(item)
    return itens, descartados


def resumo_por_bairro(itens):
    contagem = Counter(item["neighborhood"] or "vazio" for item in itens)
    return dict(sorted(contagem.items()))


def resumo_por_tipo(itens):
    nomes = {valor: chave for chave, valor in candidatos.TIPOS.items()}
    contagem = Counter(item["cuisineId"] for item in itens)
    return {nomes[tipo]: quantidade for tipo, quantidade in sorted(contagem.items())}


def gravar(caminho, release, itens):
    os.makedirs(os.path.dirname(os.path.abspath(caminho)), exist_ok=True)
    documento = {
        "release": release,
        "geradoEm": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "items": itens,
    }
    with open(caminho, "w", encoding="utf-8") as arquivo:
        json.dump(documento, arquivo, ensure_ascii=False, indent=1)
        arquivo.write("\n")


def principal(argv):
    parser = argparse.ArgumentParser(description="Gera o arquivo de candidatos de Palmas a partir do Overture.")
    parser.add_argument("--release", required=True, help="versão do Overture, como 2026-12-16.0")
    parser.add_argument("--fonte", help="parquet local ou glob, no lugar do S3 (para testes e cópias locais)")
    parser.add_argument("--saida", help="arquivo JSON de saída")
    argumentos = parser.parse_args(argv)
    release = candidatos.validar_release(argumentos.release)
    fonte = argumentos.fonte or FONTE_S3.format(release=release)
    saida = argumentos.saida or os.path.join(SAIDA_PADRAO, f"candidatos-palmas-{release}.json")
    linhas = carregar(fonte)
    stats = estatisticas(linhas)
    stats["sem_taxonomia_no_retangulo_entre_confiaveis"] = contar_sem_taxonomia(fonte)
    palmas = [l for l in linhas if l["confianca"] is not None and l["confianca"] >= candidatos.CONFIANCA_MINIMA
              and candidatos.esta_no_escopo(l)]
    itens, descartados = montar_itens(palmas)
    gravar(saida, release, itens)
    print(json.dumps({"release": release, "estatisticas": stats, "itens": len(itens),
                      "descartados": dict(descartados), "por_tipo": resumo_por_tipo(itens),
                      "por_bairro": resumo_por_bairro(itens),
                      "saida": saida}, ensure_ascii=False, indent=1))
    return 0


if __name__ == "__main__":
    sys.exit(principal(sys.argv[1:]))
