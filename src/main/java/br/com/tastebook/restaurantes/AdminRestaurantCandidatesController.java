package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.contas.AdminGuard;
import br.com.tastebook.restaurantes.docs.AdminRestaurantCandidatesApi;
import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin/restaurant-candidates")
@PreAuthorize(AdminGuard.IS_ADMIN)
@RequiredArgsConstructor
class AdminRestaurantCandidatesController implements AdminRestaurantCandidatesApi {

    private final AdminRestaurantCandidatesService service;

    @Override
    @PostMapping
    public ImportCandidatesResponse importBatch(
            @AuthenticationPrincipal Jwt jwt, @RequestBody ImportCandidatesRequest request) {
        return service.importBatch(CurrentUser.id(jwt), request);
    }

}
