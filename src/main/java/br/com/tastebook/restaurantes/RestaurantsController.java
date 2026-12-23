package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.PlainText;
import br.com.tastebook.restaurantes.docs.RestaurantsApi;
import br.com.tastebook.restaurantes.dto.RestaurantDetailResponse;
import br.com.tastebook.restaurantes.dto.RestaurantSummaryResponse;
import java.beans.PropertyEditorSupport;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
class RestaurantsController implements RestaurantsApi {

    private final RestaurantsService service;

    @InitBinder("q")
    void stripSearchTerm(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(PlainText.strip(text));
            }
        });
    }

    @Override
    @GetMapping
    public PageResponse<RestaurantSummaryResponse> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(CurrentUser.id(jwt), q, page, size);
    }

    @Override
    @GetMapping("/{id}")
    public RestaurantDetailResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.get(CurrentUser.id(jwt), id);
    }

}
