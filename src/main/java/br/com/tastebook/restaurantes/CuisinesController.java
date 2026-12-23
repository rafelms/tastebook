package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.restaurantes.docs.CuisinesApi;
import br.com.tastebook.restaurantes.dto.CuisineResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/cuisines")
@RequiredArgsConstructor
class CuisinesController implements CuisinesApi {

    private final CuisinesService service;

    @Override
    @GetMapping
    public PageResponse<CuisineResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(page, size);
    }

}
