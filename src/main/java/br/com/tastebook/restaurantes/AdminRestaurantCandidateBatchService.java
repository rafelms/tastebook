package br.com.tastebook.restaurantes;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.CandidateFailureReason;
import br.com.tastebook.restaurantes.dto.CandidateBatchEditRequest;
import br.com.tastebook.restaurantes.dto.CandidateBatchResponse;
import br.com.tastebook.restaurantes.dto.CandidateFailureResponse;
import br.com.tastebook.restaurantes.dto.CandidateIdsRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
class AdminRestaurantCandidateBatchService {

    private static final String DUPLICATE_INDEX = "restaurants_nome_endereco_cidade_uq";

    private final CandidateItemActions items;
    private final CuisineRepository cuisines;
    private final RateLimiter rateLimiter;

    CandidateBatchResponse edit(UUID adminId, CandidateBatchEditRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        Short cuisineId = request.cuisineId() == null ? null : request.cuisineId().shortValue();
        if (cuisineId != null && cuisines.findCuisine(cuisineId).isEmpty()) {
            throw new ApiException(ErrorType.BUSINESS_RULE, "Tipo de comida não encontrado");
        }
        return run("corrigir", adminId, request.ids(),
                id -> items.changeNeighborhoodAndCuisine(id, request.neighborhood(), cuisineId));
    }

    CandidateBatchResponse discard(UUID adminId, CandidateIdsRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        return run("descartar", adminId, request.ids(), items::discard);
    }

    CandidateBatchResponse restore(UUID adminId, CandidateIdsRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        return run("restaurar", adminId, request.ids(), items::restore);
    }

    CandidateBatchResponse approve(UUID adminId, CandidateIdsRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        return run("aprovar", adminId, request.ids(), items::approve);
    }

    private CandidateBatchResponse run(
            String action, UUID adminId, List<UUID> ids, Function<UUID, Optional<CandidateFailureResponse>> step) {
        List<CandidateFailureResponse> failures = new ArrayList<>();
        for (UUID id : ids) {
            attempt(id, step).ifPresent(failures::add);
        }
        int done = ids.size() - failures.size();
        log.info("Ação em lote feita: action={} done={} failed={} adminId={}", action, done, failures.size(), adminId);
        return new CandidateBatchResponse(done, failures);
    }

    private Optional<CandidateFailureResponse> attempt(
            UUID id, Function<UUID, Optional<CandidateFailureResponse>> action) {
        try {
            return action.apply(id);
        } catch (DataAccessResourceFailureException ex) {
            throw ex;
        } catch (DataIntegrityViolationException ex) {
            if (isDuplicateRestaurant(ex)) {
                return Optional.of(CandidateFailureResponse.of(id, CandidateFailureReason.duplicate));
            }
            return internalError(id, ex);
        } catch (DataAccessException ex) {
            return internalError(id, ex);
        }
    }

    private static Optional<CandidateFailureResponse> internalError(UUID id, DataAccessException ex) {
        log.error("Erro de banco ao processar candidato no lote: candidateId={}", id, ex);
        return Optional.of(CandidateFailureResponse.of(id, CandidateFailureReason.internal_error));
    }

    private static boolean isDuplicateRestaurant(DataIntegrityViolationException ex) {
        return ex.getCause() instanceof ConstraintViolationException violation
                && DUPLICATE_INDEX.equals(violation.getConstraintName());
    }

}
