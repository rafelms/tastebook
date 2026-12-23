package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.restaurantes.dto.CuisineResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CuisinesService {

    private final CuisineRepository repository;

    PageResponse<CuisineResponse> list(int page, int size) {
        return PageResponse.from(repository.findPage(PageRequest.of(page, size)), CuisineResponse::from);
    }

}
