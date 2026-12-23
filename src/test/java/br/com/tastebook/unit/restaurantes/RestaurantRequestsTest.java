package br.com.tastebook.unit.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.restaurantes.domain.RestaurantDetails;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CreateRestaurantRequest;
import br.com.tastebook.restaurantes.dto.UpdateRestaurantRequest;
import org.junit.jupiter.api.Test;

class RestaurantRequestsTest {

    @Test
    void createRequestStripsTextsAndStartsActive() {
        CreateRestaurantRequest request = new CreateRestaurantRequest(
                "  Sushi ", " Rua 1 ", " Centro ", 1721000, 1, -10.0, -48.0);

        assertThat(request.toDetails()).isEqualTo(new RestaurantDetails(
                "Sushi", "Rua 1", "Centro", 1721000, (short) 1, -10.0, -48.0, RestaurantStatus.active));
    }

    @Test
    void updateRequestChangesOnlySentFields() {
        RestaurantDetails current = new RestaurantDetails(
                "Sushi", "Rua 1", "Centro", 1721000, (short) 1, -10.0, -48.0, RestaurantStatus.active);
        UpdateRestaurantRequest request = new UpdateRestaurantRequest(
                " Novo ", null, null, null, 2, null, null, RestaurantStatus.hidden);

        assertThat(request.applyTo(current)).isEqualTo(new RestaurantDetails(
                "Novo", "Rua 1", "Centro", 1721000, (short) 2, -10.0, -48.0, RestaurantStatus.hidden));
    }

}
