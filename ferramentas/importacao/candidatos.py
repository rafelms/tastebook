import re
import unicodedata

CIDADE_PALMAS = 1721000
CONFIANCA_MINIMA = 0.7
UF_ACEITAS = (None, "", "TO", "BR-TO")
RELEASE_FORMATO = re.compile(r"^\d{4}-\d{2}-\d{2}\.\d+$")
BBOX_PALMAS = {"xmin": (-48.45, -48.20), "ymin": (-10.42, -10.05)}

TIPOS = {
    "japonesa": 1,
    "italiana": 2,
    "nordestina": 3,
    "mexicana": 4,
    "arabe": 5,
    "vegana": 6,
    "brasileira": 7,
    "chinesa": 8,
    "hamburguer": 9,
    "pizza": 10,
    "churrasco": 11,
    "frutos-do-mar": 12,
    "cafe": 13,
    "bar": 14,
    "doces-e-sorvetes": 15,
    "lanches": 16,
    "outros": 17,
}

CATEGORIA_PARA_TIPO = {
    "japanese_restaurant": "japonesa",
    "sushi_restaurant": "japonesa",
    "italian_restaurant": "italiana",
    "brazilian_restaurant": "brasileira",
    "mexican_restaurant": "mexicana",
    "taco_restaurant": "mexicana",
    "middle_eastern_restaurant": "arabe",
    "arabian_restaurant": "arabe",
    "doner_kebab_restaurant": "arabe",
    "vegetarian_restaurant": "vegana",
    "vegan_restaurant": "vegana",
    "chinese_restaurant": "chinesa",
    "burger_restaurant": "hamburguer",
    "pizza_restaurant": "pizza",
    "barbecue_restaurant": "churrasco",
    "steakhouse": "churrasco",
    "seafood_restaurant": "frutos-do-mar",
    "coffee_shop": "cafe",
    "cafe": "cafe",
    "cafeteria": "cafe",
    "tea_room": "cafe",
    "bakery": "cafe",
    "bar": "bar",
    "beer_bar": "bar",
    "cocktail_bar": "bar",
    "dive_bar": "bar",
    "pub": "bar",
    "lounge": "bar",
    "brewery": "bar",
    "beer_garden": "bar",
    "gastropub": "bar",
    "ice_cream_shop": "doces-e-sorvetes",
    "gelato_shop": "doces-e-sorvetes",
    "dessert_shop": "doces-e-sorvetes",
    "donut_shop": "doces-e-sorvetes",
    "chocolatier": "doces-e-sorvetes",
    "candy_store": "doces-e-sorvetes",
    "fast_food_restaurant": "lanches",
    "food_truck_stand": "lanches",
    "hot_dog_restaurant": "lanches",
    "sandwich_shop": "lanches",
    "diner": "lanches",
    "smoothie_juice_bar": "lanches",
}

OUTROS = "outros"


def tipo_de_comida(categoria):
    slug = CATEGORIA_PARA_TIPO.get(categoria, OUTROS)
    return TIPOS[slug]


LOCALIDADES_SEM_MUNICIPIO = ("", "plano diretor sul")


def municipio_de_palmas(localidade, uf):
    if uf not in UF_ACEITAS:
        return False
    normalizado = re.sub(r"\s+", " ", _sem_acento(localidade or "").lower()).strip()
    normalizado = re.sub(r",\s*to$", "", normalizado).strip()
    return normalizado in LOCALIDADES_SEM_MUNICIPIO or normalizado == "palmas"


def dentro_do_retangulo(xmin, ymin):
    return (BBOX_PALMAS["xmin"][0] <= xmin <= BBOX_PALMAS["xmin"][1]
            and BBOX_PALMAS["ymin"][0] <= ymin <= BBOX_PALMAS["ymin"][1])


def validar_release(release):
    if not RELEASE_FORMATO.match(release or ""):
        raise ValueError("release inválida: use o formato AAAA-MM-DD.N, como 2026-12-16.0")
    return release


def texto_aceito(valor, maximo, minimo=1):
    if valor is None:
        return None
    limpo = valor.strip()
    if not (minimo <= len(limpo) <= maximo):
        return None
    if any(_caractere_proibido(c) for c in limpo):
        return None
    if not any(_visivel(c) for c in limpo):
        return None
    return limpo


CEP_GENERICO = "77000000"


def cep_aceito(valor):
    if valor is None:
        return None
    digitos = re.sub(r"[\s.\-]", "", valor)
    if not re.fullmatch(r"77\d{6}", digitos) or digitos == CEP_GENERICO:
        return None
    return digitos


def nome_aceito(valor):
    return texto_aceito(valor, 120)


def endereco_aceito(valor):
    return texto_aceito(valor, 200)


def id_de_origem_aceito(valor):
    return texto_aceito(valor, 100)


PLANO_DIRETOR_SUL = "Plano Diretor Sul"
PLANO_DIRETOR_NORTE = "Plano Diretor Norte"

SIGLAS_SUL = ("arse", "arso", "acse", "acso", "asr se", "acsu se", "acsu so", "acsv se", "acsv so")
SIGLAS_NORTE = ("arne", "arno", "acne", "acno", "asr ne", "acsu ne", "acsu no", "acsv ne", "acsv no")

BAIRROS_COM_NOME_PROPRIO = {
    "taquaralto": "Taquaralto",
    "aureny": "Aureny",
    "graciosa": "Praia da Graciosa",
    "taquarucu": "Taquaruçu",
}

PLANO_DIRETOR_POR_EXTENSO = {
    "plano diretor sul": PLANO_DIRETOR_SUL,
    "plano diretor norte": PLANO_DIRETOR_NORTE,
}

PRECEDIDO_DE_VIA = re.compile(r"(^|\s)(avenida|av|rua|pra|para)$")


def endereco_cita_luzimangues(endereco):
    if not endereco:
        return False
    return bool(re.search(r"\bluzimangues\b", re.sub(r"\W+", " ", _sem_acento(endereco).lower())))


def esta_no_escopo(linha):
    return (not endereco_cita_luzimangues(linha["endereco"])
            and municipio_de_palmas(linha["localidade"], linha["uf"]))


def bairro_sugerido(endereco):
    if not endereco:
        return None
    normalizado = re.sub(r"\W+", " ", _sem_acento(endereco.replace("\\n", " ")).lower()).strip()
    encontrados = set()
    if re.search(r"\b\d{1,4}\s*sul\b", normalizado) or _tem_sigla(normalizado, SIGLAS_SUL):
        encontrados.add(PLANO_DIRETOR_SUL)
    if re.search(r"\b\d{1,4}\s*norte\b", normalizado) or _tem_sigla(normalizado, SIGLAS_NORTE):
        encontrados.add(PLANO_DIRETOR_NORTE)
    for trecho, nome in BAIRROS_COM_NOME_PROPRIO.items():
        if _nome_de_bairro_no_endereco(normalizado, trecho):
            encontrados.add(nome)
    if not encontrados:
        for trecho, nome in PLANO_DIRETOR_POR_EXTENSO.items():
            if re.search(r"\b" + trecho + r"\b", normalizado):
                encontrados.add(nome)
    if len(encontrados) == 1:
        return encontrados.pop()
    return None


def _nome_de_bairro_no_endereco(normalizado, trecho):
    for ocorrencia in re.finditer(r"\b" + trecho + r"\b", normalizado):
        antes = normalizado[:ocorrencia.start()].rstrip()
        if not PRECEDIDO_DE_VIA.search(antes):
            return True
    return False


def _tem_sigla(normalizado, siglas):
    return any(re.search(r"\b" + sigla + r"\b", normalizado) for sigla in siglas)


def item_do_lote(linha):
    nome = nome_aceito(linha["nome"])
    id_origem = id_de_origem_aceito(linha["id"])
    if nome is None or id_origem is None:
        return None
    lat = round((linha["ymin"] + linha["ymax"]) / 2, 6)
    lng = round((linha["xmin"] + linha["xmax"]) / 2, 6)
    if not (-90 <= lat <= 90 and -180 <= lng <= 180):
        return None
    return {
        "source": "overture",
        "sourceId": id_origem,
        "name": nome,
        "cityId": CIDADE_PALMAS,
        "cuisineId": tipo_de_comida(linha["categoria"]),
        "lat": lat,
        "lng": lng,
        "confidence": round(linha["confianca"], 2),
        "address": endereco_aceito(linha["endereco"]),
        "neighborhood": bairro_sugerido(endereco_aceito(linha["endereco"])),
        "postalCode": cep_aceito(linha.get("cep")),
    }


def _caractere_proibido(caractere):
    categoria = unicodedata.category(caractere)
    if categoria in ("Cc", "Cf", "Cs", "Zl", "Zp"):
        return True
    return 0x202A <= ord(caractere) <= 0x202E or 0x2066 <= ord(caractere) <= 0x206F


def _visivel(caractere):
    if caractere in "\u115F\u1160\u2800\u3164\uFFA0":
        return False
    return unicodedata.category(caractere) not in ("Zs", "Zl", "Zp", "Cc", "Cf", "Cs", "Mn", "Me")


def _sem_acento(texto):
    return unicodedata.normalize("NFKD", texto).encode("ascii", "ignore").decode("ascii")
