package br.com.tastebook.unit.restaurantes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.restaurantes.domain.RestaurantScore;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class RestaurantScoreTest {

    @Test
    void averageWithOneDecimalBecomesTenths() {
        assertThat(RestaurantScore.of(new BigDecimal("9.5"), 2)).isEqualTo(new RestaurantScore(95, 2));
        assertThat(RestaurantScore.of(new BigDecimal("0.7"), 1).rating()).isEqualTo(7);
        assertThat(RestaurantScore.of(new BigDecimal("10.0"), 1).rating()).isEqualTo(100);
    }

}
