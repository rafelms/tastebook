package br.com.tastebook.visitas;

import br.com.tastebook.contas.AuthorInfo;
import br.com.tastebook.restaurantes.RestaurantInfo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record VisitInfo(
        UUID id,
        AuthorInfo author,
        RestaurantInfo restaurant,
        int stars,
        String comment,
        List<VisitDishInfo> dishes,
        Instant createdAt) {
}
