package br.com.tastebook.unit.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.restaurantes.domain.PostalCode;
import br.com.tastebook.restaurantes.domain.RestaurantDetails;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CreateRestaurantRequest;
import br.com.tastebook.restaurantes.dto.UpdateRestaurantRequest;
import org.junit.jupiter.api.Test;

class RestaurantRequestsTest {

    @Test
    void createRequestStripsTextsNormalizesPostalCodeAndStartsActive() {
        CreateRestaurantRequest request = new CreateRestaurantRequest(
                "  Sushi ", " Rua 1 ", " Centro ", "77001-000", 1721000, 1, -10.0, -48.0);

        assertThat(request.toDetails()).isEqualTo(new RestaurantDetails(
                "Sushi", "Rua 1", "Centro", "77001000", 1721000, (short) 1, -10.0, -48.0, RestaurantStatus.active));
    }

    @Test
    void updateRequestChangesOnlySentFields() {
        RestaurantDetails current = new RestaurantDetails(
                "Sushi", "Rua 1", "Centro", "77001000", 1721000, (short) 1, -10.0, -48.0, RestaurantStatus.active);
        UpdateRestaurantRequest request = new UpdateRestaurantRequest(
                " Novo ", null, null, null, null, 2, null, null, RestaurantStatus.hidden);

        assertThat(request.applyTo(current)).isEqualTo(new RestaurantDetails(
                "Novo", "Rua 1", "Centro", "77001000", 1721000, (short) 2, -10.0, -48.0, RestaurantStatus.hidden));
        assertThat(request.changesBeyondStatus()).isTrue();
    }

    @Test
    void updateRequestWithOnlyStatusChangesNothingElse() {
        UpdateRestaurantRequest request = new UpdateRestaurantRequest(
                null, null, null, null, null, null, null, null, RestaurantStatus.hidden);

        assertThat(request.changesBeyondStatus()).isFalse();
    }

    @Test
    void postalCodeAcceptsDigitsWithOrWithoutHyphenOnly() {
        assertThat(PostalCode.normalize("77001-000")).isEqualTo("77001000");
        assertThat(PostalCode.normalize(" 77001000 ")).isEqualTo("77001000");
        assertThat(PostalCode.normalize("7-7000123")).isEqualTo("7-7000123");
        assertThat(PostalCode.normalize(null)).isNull();
        assertThat("77001000").matches(PostalCode.PATTERN);
        assertThat("77000000").doesNotMatch(PostalCode.PATTERN);
        assertThat("7700100").doesNotMatch(PostalCode.PATTERN);
    }

    @Test
    void importedPostalCodeGenericOrBlankBecomesEmpty() {
        assertThat(PostalCode.fromImport("77000-000")).isNull();
        assertThat(PostalCode.fromImport("77000000")).isNull();
        assertThat(PostalCode.fromImport("  ")).isNull();
        assertThat(PostalCode.fromImport(null)).isNull();
        assertThat(PostalCode.fromImport("77001-000")).isEqualTo("77001000");
    }

}
