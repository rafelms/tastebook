package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.restaurantes.docs.DishesApi;
import br.com.tastebook.restaurantes.dto.DishResponse;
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
@RequestMapping("/api/restaurants/{id}/dishes")
@RequiredArgsConstructor
class DishesController implements DishesApi {

    private final DishesService service;

    @Override
    @GetMapping
    public PageResponse<DishResponse> menu(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.menu(CurrentUser.id(jwt), id, q, page, size);
    }

}
