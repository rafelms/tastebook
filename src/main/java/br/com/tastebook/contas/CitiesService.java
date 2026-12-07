package br.com.tastebook.contas;

import br.com.tastebook.contas.domain.City;
import br.com.tastebook.contas.domain.SearchTerms;
import br.com.tastebook.contas.dto.CityResponse;
import br.com.tastebook.contas.dto.PageResponse;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CitiesService {

    static final int MIN_TERM_LENGTH = 2;

    private final CityRepository repository;
    private final RateLimiter rateLimiter;

    PageResponse<CityResponse> search(UUID userId, String query, int page, int size) {
        rateLimiter.acquire(RateLimitPolicy.CITY_SEARCH, userId);
        String term = query.strip();
        if (term.length() < MIN_TERM_LENGTH) {
            throw new ApiException(ErrorType.BAD_REQUEST, "Digite pelo menos 2 letras para buscar a cidade");
        }
        return PageResponse.from(
                repository.search(SearchTerms.escapeLike(term), PageRequest.of(page, size)),
                CityResponse::from);
    }

    City find(Integer id) {
        return repository.findCity(id)
                .orElseThrow(() -> new ApiException(ErrorType.BUSINESS_RULE, "Cidade não encontrada"));
    }

}
