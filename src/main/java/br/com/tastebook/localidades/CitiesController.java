package br.com.tastebook.localidades;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.localidades.docs.CitiesApi;
import br.com.tastebook.localidades.dto.CityResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
class CitiesController implements CitiesApi {

    private final CitiesService service;

    @Override
    @GetMapping
    public PageResponse<CityResponse> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(CurrentUser.id(jwt), q, page, size);
    }

}
