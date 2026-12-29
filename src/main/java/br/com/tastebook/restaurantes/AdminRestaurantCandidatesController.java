package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.contas.AdminGuard;
import br.com.tastebook.restaurantes.docs.AdminRestaurantCandidatesApi;
import br.com.tastebook.restaurantes.domain.CandidateStatus;
import br.com.tastebook.restaurantes.dto.CandidateBatchEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateBatchResponse;
import br.com.tastebook.restaurantes.dto.CandidateEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateIdsRequest;
import br.com.tastebook.restaurantes.dto.CandidateResponse;
import br.com.tastebook.restaurantes.dto.ImportCandidatesRequest;
import br.com.tastebook.restaurantes.dto.ImportCandidatesResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/admin/restaurant-candidates")
@PreAuthorize(AdminGuard.IS_ADMIN)
@RequiredArgsConstructor
class AdminRestaurantCandidatesController implements AdminRestaurantCandidatesApi {

    private final AdminRestaurantCandidatesService service;
    private final AdminRestaurantCandidateBatchService batch;

    @Override
    @PostMapping
    public ImportCandidatesResponse importBatch(
            @AuthenticationPrincipal Jwt jwt, @RequestBody ImportCandidatesRequest request) {
        return service.importBatch(CurrentUser.id(jwt), request);
    }

    @Override
    @GetMapping
    public PageResponse<CandidateResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "pending") CandidateStatus status,
            @RequestParam(required = false) Integer cuisineId,
            @RequestParam(defaultValue = "false") boolean missingNeighborhood,
            @RequestParam(defaultValue = "false") boolean missingPostalCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(CurrentUser.id(jwt), q, status, cuisineId, missingNeighborhood, missingPostalCode,
                page, size);
    }

    @Override
    @PatchMapping("/{id}")
    public CandidateResponse edit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody CandidateEditRequest request) {
        return service.edit(CurrentUser.id(jwt), id, request);
    }

    @Override
    @PatchMapping
    public CandidateBatchResponse editBatch(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CandidateBatchEditRequest request) {
        return batch.edit(CurrentUser.id(jwt), request);
    }

    @Override
    @PostMapping("/approve")
    public CandidateBatchResponse approve(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CandidateIdsRequest request) {
        return batch.approve(CurrentUser.id(jwt), request);
    }

    @Override
    @PostMapping("/discard")
    public CandidateBatchResponse discard(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CandidateIdsRequest request) {
        return batch.discard(CurrentUser.id(jwt), request);
    }

    @Override
    @PostMapping("/restore")
    public CandidateBatchResponse restore(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CandidateIdsRequest request) {
        return batch.restore(CurrentUser.id(jwt), request);
    }

}
