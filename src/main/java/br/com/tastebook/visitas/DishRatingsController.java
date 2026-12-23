package br.com.tastebook.visitas;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.visitas.docs.DishRatingsApi;
import br.com.tastebook.visitas.dto.DishRatingResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/dishes/{id}/ratings")
@RequiredArgsConstructor
class DishRatingsController implements DishRatingsApi {

    private final VisitListsService service;

    @Override
    @GetMapping
    public CursorPage<DishRatingResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return service.dishRatings(CurrentUser.id(jwt), id, cursor, size);
    }

}
