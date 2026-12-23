package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.contas.AdminGuard;
import br.com.tastebook.restaurantes.docs.AdminRestaurantsApi;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CreateRestaurantRequest;
import br.com.tastebook.restaurantes.dto.RestaurantResponse;
import br.com.tastebook.restaurantes.dto.UpdateRestaurantRequest;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin/restaurants")
@PreAuthorize(AdminGuard.IS_ADMIN)
@RequiredArgsConstructor
class AdminRestaurantsController implements AdminRestaurantsApi {

    private final AdminRestaurantsService service;

    @Override
    @GetMapping
    public PageResponse<RestaurantResponse> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) RestaurantStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(CurrentUser.id(jwt), q, status, page, size);
    }

    @Override
    @PostMapping
    public ResponseEntity<RestaurantResponse> create(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CreateRestaurantRequest request) {
        RestaurantResponse created = service.create(CurrentUser.id(jwt), request);
        return ResponseEntity.created(URI.create("/api/admin/restaurants/" + created.id())).body(created);
    }

    @Override
    @PatchMapping("/{id}")
    public RestaurantResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody UpdateRestaurantRequest request) {
        return service.update(CurrentUser.id(jwt), id, request);
    }

}
