import json
import unittest

import candidatos


def linha(**campos):
    base = {"id": "abc-1", "nome": "Pizzaria Central", "endereco": "Quadra 104 Sul, Rua SE 1, 10",
            "localidade": "Palmas", "uf": "BR-TO", "categoria": "pizza_restaurant", "confianca": 0.91,
            "xmin": -48.33, "ymin": -10.18, "xmax": -48.33, "ymax": -10.18}
    base.update(campos)
    return base


class TiposDeComidaTest(unittest.TestCase):

    def test_known_categories_map_to_the_seeded_type_ids(self):
        self.assertEqual(10, candidatos.tipo_de_comida("pizza_restaurant"))
        self.assertEqual(9, candidatos.tipo_de_comida("burger_restaurant"))
        self.assertEqual(1, candidatos.tipo_de_comida("japanese_restaurant"))
        self.assertEqual(14, candidatos.tipo_de_comida("bar"))
        self.assertEqual(15, candidatos.tipo_de_comida("ice_cream_shop"))
        self.assertEqual(13, candidatos.tipo_de_comida("bakery"))
        self.assertEqual(16, candidatos.tipo_de_comida("fast_food_restaurant"))
        self.assertEqual(11, candidatos.tipo_de_comida("steakhouse"))

    def test_unmatched_or_missing_category_becomes_outros(self):
        self.assertEqual(17, candidatos.tipo_de_comida("restaurant"))
        self.assertEqual(17, candidatos.tipo_de_comida("bar_and_grill_restaurant"))
        self.assertEqual(17, candidatos.tipo_de_comida(None))

    def test_type_table_matches_the_seeded_ids_one_to_seventeen(self):
        self.assertEqual(set(range(1, 18)), set(candidatos.TIPOS.values()))
        self.assertEqual(17, len(candidatos.TIPOS))
        self.assertEqual(17, candidatos.TIPOS["outros"])


class MunicipioTest(unittest.TestCase):

    def test_palmas_spellings_are_accepted(self):
        self.assertTrue(candidatos.municipio_de_palmas("Palmas", "BR-TO"))
        self.assertTrue(candidatos.municipio_de_palmas("PALMAS", None))
        self.assertTrue(candidatos.municipio_de_palmas("Palmas, TO", "BR-TO"))
        self.assertTrue(candidatos.municipio_de_palmas("palmas", "TO"))
        self.assertTrue(candidatos.municipio_de_palmas("Palmas", ""))

    def test_other_municipalities_and_states_are_rejected(self):
        self.assertFalse(candidatos.municipio_de_palmas("Porto Nacional", "BR-TO"))
        self.assertFalse(candidatos.municipio_de_palmas("Palmas", "PR"))
        self.assertFalse(candidatos.municipio_de_palmas("Taguatinga", "BR-TO"))
        self.assertFalse(candidatos.municipio_de_palmas("Palmas", "XX"))

    def test_locality_missing_or_plano_diretor_sul_stays_inside_palmas(self):
        self.assertTrue(candidatos.municipio_de_palmas(None, "BR-TO"))
        self.assertTrue(candidatos.municipio_de_palmas("", None))
        self.assertTrue(candidatos.municipio_de_palmas("Plano Diretor Sul", "BR-TO"))

    def test_rectangle_keeps_points_inside_the_box_only(self):
        self.assertTrue(candidatos.dentro_do_retangulo(-48.33, -10.18))
        self.assertFalse(candidatos.dentro_do_retangulo(-51.0, -25.0))


class TextoTest(unittest.TestCase):

    def test_text_is_stripped_and_kept_when_valid(self):
        self.assertEqual("Bar do Zé", candidatos.nome_aceito("  Bar do Zé  "))

    def test_empty_or_invisible_text_is_refused(self):
        self.assertIsNone(candidatos.nome_aceito("   "))
        self.assertIsNone(candidatos.nome_aceito("\u3164"))
        self.assertIsNone(candidatos.nome_aceito(None))

    def test_control_and_bidi_characters_are_refused(self):
        self.assertIsNone(candidatos.nome_aceito("Bar\nDois"))
        self.assertIsNone(candidatos.nome_aceito("Bar\u202eDois"))
        self.assertIsNone(candidatos.nome_aceito("Bar\u0007"))

    def test_limits_match_the_api(self):
        self.assertIsNotNone(candidatos.nome_aceito("a" * 120))
        self.assertIsNone(candidatos.nome_aceito("a" * 121))
        self.assertIsNotNone(candidatos.endereco_aceito("a" * 200))
        self.assertIsNone(candidatos.endereco_aceito("a" * 201))
        self.assertIsNone(candidatos.id_de_origem_aceito("a" * 101))

    def test_sql_and_html_are_kept_as_plain_text(self):
        valor = "<b>x</b>'; drop table restaurants; --"
        self.assertEqual(valor, candidatos.nome_aceito(valor))


class ItemDoLoteTest(unittest.TestCase):

    def test_item_has_only_the_contract_fields(self):
        item = candidatos.item_do_lote(linha())

        self.assertEqual({"source", "sourceId", "name", "cityId", "cuisineId", "lat", "lng", "confidence",
                          "address", "neighborhood", "postalCode"}, set(item))
        self.assertEqual("overture", item["source"])
        self.assertEqual(1721000, item["cityId"])
        self.assertEqual(10, item["cuisineId"])
        self.assertEqual("Plano Diretor Sul", item["neighborhood"])

    def test_coordinates_come_from_the_bbox_centre_and_confidence_is_rounded(self):
        item = candidatos.item_do_lote(linha(xmin=-48.4, xmax=-48.2, ymin=-10.2, ymax=-10.0, confianca=0.8734))

        self.assertEqual(-48.3, item["lng"])
        self.assertEqual(-10.1, item["lat"])
        self.assertEqual(0.87, item["confidence"])

    def test_empty_address_becomes_null(self):
        self.assertIsNone(candidatos.item_do_lote(linha(endereco=None))["address"])
        self.assertIsNone(candidatos.item_do_lote(linha(endereco="  "))["address"])

    def test_item_without_a_usable_name_is_skipped(self):
        self.assertIsNone(candidatos.item_do_lote(linha(nome=" ")))
        self.assertIsNone(candidatos.item_do_lote(linha(id="")))

    def test_item_with_coordinates_out_of_range_is_skipped(self):
        self.assertIsNone(candidatos.item_do_lote(linha(xmin=-200, xmax=-200)))

    def test_item_serialises_accents_without_escapes_and_stays_small(self):
        item = candidatos.item_do_lote(linha(nome="Hambúrguer do Chão", endereco="Quadra 104 Sul, Rua SE 1, 10"))

        serialised = json.dumps(item, ensure_ascii=False)

        self.assertIn("Hambúrguer do Chão", serialised)
        self.assertLess(len(serialised.encode("utf-8")), 360)


class BairroSugeridoTest(unittest.TestCase):

    def test_quadra_sul_and_norte_map_to_plano_diretor(self):
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Quadra 1006 Sul, Alameda X, 10"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("Quadra 1006 Norte, Alameda X, 10"))

    def test_old_codes_map_to_sul_and_norte(self):
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("AE 51 ARSE 35, 3"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ARSO 10, lote 2"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ACSE 10"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ACSO 10"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ASR SE 20"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ARNE 35"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ARNO 35 lote 2"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ACNE 5"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ACNO 5"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ASR NE 12"))

    def test_avenues_with_sector_codes_do_not_tell_sul_or_norte(self):
        self.assertIsNone(candidatos.bairro_sugerido("Av. NS-02, 10"))
        self.assertIsNone(candidatos.bairro_sugerido("Av. LO-05, 3"))

    def test_sul_and_norte_in_the_same_address_leave_it_empty(self):
        self.assertIsNone(candidatos.bairro_sugerido("Quadra 104 Sul e Quadra 104 Norte"))

    def test_named_neighbourhoods_keep_their_own_name(self):
        self.assertEqual("Taquaralto", candidatos.bairro_sugerido("Taquaralto, Rua 3"))
        self.assertEqual("Praia da Graciosa", candidatos.bairro_sugerido("Praia da Graciosa, 4"))
        self.assertEqual("Taquaruçu", candidatos.bairro_sugerido("Taquaruçu Grande"))
        self.assertEqual("Aureny", candidatos.bairro_sugerido("Aureny III"))

    def test_graciosa_alone_is_praia_da_graciosa(self):
        self.assertEqual("Praia da Graciosa", candidatos.bairro_sugerido("Graciosa"))
        self.assertEqual("Praia da Graciosa", candidatos.bairro_sugerido("Graciosa - Orla Ape 1, SN"))
        self.assertEqual("Praia da Graciosa",
                         candidatos.bairro_sugerido("Alameda 11 Qd 12 Lote 01-A Graciosa, Av. Orla 14"))

    def test_neighbourhood_name_right_after_a_street_word_does_not_count(self):
        self.assertIsNone(candidatos.bairro_sugerido("Quadra 04 - Lote 01 - Avenida Taquaruçu, 62-126"))
        self.assertIsNone(candidatos.bairro_sugerido("Quadra 04 - Lote 01 - Av. Taquaruçu, 62-126"))
        self.assertIsNone(candidatos.bairro_sugerido("Rua Taquaralto, 3"))
        self.assertIsNone(candidatos.bairro_sugerido("Saída pra Taquaruçu Santa Fé 4"))
        self.assertIsNone(candidatos.bairro_sugerido("Saida para Taquaruçu Santa Fe 4"))

    def test_name_counts_when_another_occurrence_is_not_after_a_street_word(self):
        self.assertEqual("Taquaruçu", candidatos.bairro_sugerido("Avenida Taquaruçu, 62 - Taquaruçu Grande"))

    def test_plano_diretor_written_out_counts_when_nothing_else_is_recognised(self):
        self.assertEqual("Plano Diretor Sul",
                         candidatos.bairro_sugerido("Av. LO 5, 2 - Plano Diretor Sul, Palmas - TO"))
        self.assertEqual("Plano Diretor Norte",
                         candidatos.bairro_sugerido("Quadra 10 - Plano Diretor Norte, Palmas - TO"))

    def test_plano_diretor_written_out_does_not_override_a_named_neighbourhood(self):
        self.assertEqual("Praia da Graciosa",
                         candidatos.bairro_sugerido("Praia da Graciosa - Plano Diretor Sul"))

    def test_plano_diretor_written_out_with_sul_and_norte_leaves_it_empty(self):
        self.assertIsNone(candidatos.bairro_sugerido("Plano Diretor Sul - Plano Diretor Norte"))

    def test_two_different_neighbourhoods_leave_it_empty(self):
        self.assertIsNone(candidatos.bairro_sugerido("Quadra 104 Sul, Taquaralto"))
        self.assertIsNone(candidatos.bairro_sugerido("Graciosa, Taquaralto"))
        self.assertIsNone(candidatos.bairro_sugerido("Taquaruçu, Aureny"))

    def test_quadra_without_space_before_sul_counts(self):
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Quadra 308sul, Rua 3"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("Quadra 107norte, Rua 3"))

    def test_literal_backslash_n_is_a_space(self):
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Butiquim Carioca\\n601 Sul"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Butiquim Carioca\n601 Sul"))

    def test_address_with_literal_backslash_n_is_kept_as_it_came(self):
        item = candidatos.item_do_lote(linha(endereco="Butiquim Carioca\\n601 Sul"))

        self.assertEqual("Butiquim Carioca\\n601 Sul", item["address"])
        self.assertEqual("Plano Diretor Sul", item["neighborhood"])

    def test_acsu_and_acsv_with_se_or_so_are_sul(self):
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Quadra 402 S, Acsu Se 40"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("Quadra 108 Sul, Acsv-Se 13"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ACSU SO 4"))
        self.assertEqual("Plano Diretor Sul", candidatos.bairro_sugerido("ACSV SO 4"))

    def test_acsu_and_acsv_with_ne_or_no_are_norte(self):
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("Quadra 107 Norte, ACSU NO 13"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ACSU NE 13"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ACSV NE 13"))
        self.assertEqual("Plano Diretor Norte", candidatos.bairro_sugerido("ACSV NO 13"))

    def test_acsu_or_acsv_alone_tells_nothing(self):
        self.assertIsNone(candidatos.bairro_sugerido("ACSU 40"))
        self.assertIsNone(candidatos.bairro_sugerido("Acsv-24"))

    def test_address_without_a_recognisable_name_is_empty(self):
        self.assertIsNone(candidatos.bairro_sugerido("Shopping Capim Dourado"))
        self.assertIsNone(candidatos.bairro_sugerido("Rua das Flores, 10"))
        self.assertIsNone(candidatos.bairro_sugerido("Sul"))
        self.assertIsNone(candidatos.bairro_sugerido(None))

    def test_the_address_text_is_not_rewritten(self):
        item = candidatos.item_do_lote(linha(endereco="Quadra 1006 Sul, Alameda X, 10 QI 3"))

        self.assertEqual("Quadra 1006 Sul, Alameda X, 10 QI 3", item["address"])
        self.assertEqual("Plano Diretor Sul", item["neighborhood"])


class EscopoTest(unittest.TestCase):

    def test_address_citing_luzimangues_is_out_even_if_it_declares_palmas(self):
        self.assertFalse(candidatos.esta_no_escopo(linha(localidade="Palmas", endereco="Luzimangues, lote 2")))
        self.assertFalse(candidatos.esta_no_escopo(linha(localidade=None, endereco="Rua 1, Luzimangues")))

    def test_palmas_address_is_in_scope(self):
        self.assertTrue(candidatos.esta_no_escopo(linha()))
        self.assertTrue(candidatos.esta_no_escopo(linha(localidade=None)))

    def test_porto_nacional_is_out(self):
        self.assertFalse(candidatos.esta_no_escopo(linha(localidade="Porto Nacional")))


class CepTest(unittest.TestCase):

    def test_eight_digits_in_the_77_range_are_kept(self):
        self.assertEqual("77062078", candidatos.cep_aceito("77062-078"))
        self.assertEqual("77062078", candidatos.cep_aceito("77062078"))

    def test_separators_other_than_hyphen_are_removed(self):
        self.assertEqual("77026005", candidatos.cep_aceito("77026 005"))
        self.assertEqual("77001128", candidatos.cep_aceito("77.001-128"))

    def test_generic_cep_is_refused_with_or_without_hyphen(self):
        self.assertIsNone(candidatos.cep_aceito("77000000"))
        self.assertIsNone(candidatos.cep_aceito("77000-000"))

    def test_short_placeholder_and_outside_77_range_are_refused(self):
        self.assertIsNone(candidatos.cep_aceito("77015"))
        self.assertIsNone(candidatos.cep_aceito("<<not-applicable>>"))
        self.assertIsNone(candidatos.cep_aceito("74000-000"))
        self.assertIsNone(candidatos.cep_aceito(None))

    def test_item_carries_the_postal_code_or_null(self):
        self.assertEqual("77062078", candidatos.item_do_lote(linha(cep="77062-078"))["postalCode"])
        self.assertIsNone(candidatos.item_do_lote(linha(cep="<<not-applicable>>"))["postalCode"])


class ReleaseTest(unittest.TestCase):

    def test_release_format_is_checked_before_building_a_path(self):
        self.assertEqual("2026-12-16.0", candidatos.validar_release("2026-12-16.0"))
        for invalida in ("2026-12-16", "../2026-12-16.0", "latest", "", None):
            with self.subTest(release=invalida), self.assertRaises(ValueError):
                candidatos.validar_release(invalida)


if __name__ == "__main__":
    unittest.main()
