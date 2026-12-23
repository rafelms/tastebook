package br.com.tastebook.localidades;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CityLookup {

    private final CityRepository repository;

    @Transactional(readOnly = true)
    public CityInfo require(Integer id) {
        return repository.findCity(id)
                .map(city -> new CityInfo(city.getId(), city.getName(), city.getState()))
                .orElseThrow(() -> new ApiException(ErrorType.BUSINESS_RULE, "Cidade não encontrada"));
    }

}
