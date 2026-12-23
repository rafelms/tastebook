package br.com.tastebook.restaurantes;

import br.com.tastebook.comum.PageResponse;
import br.com.tastebook.comum.SearchTerms;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.localidades.CityInfo;
import br.com.tastebook.localidades.CityLookup;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.restaurantes.domain.Cuisine;
import br.com.tastebook.restaurantes.domain.Restaurant;
import br.com.tastebook.restaurantes.domain.RestaurantDetails;
import br.com.tastebook.restaurantes.domain.RestaurantStatus;
import br.com.tastebook.restaurantes.dto.CreateRestaurantRequest;
import br.com.tastebook.restaurantes.dto.RestaurantResponse;
import br.com.tastebook.restaurantes.dto.UpdateRestaurantRequest;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class AdminRestaurantsService {

    private static final String DUPLICATE_INDEX = "restaurants_nome_endereco_cidade_uq";

    private final RestaurantRepository repository;
    private final CuisineRepository cuisineRepository;
    private final CityLookup cityLookup;
    private final RateLimiter rateLimiter;

    PageResponse<RestaurantResponse> search(
            UUID adminId, String query, RestaurantStatus status, int page, int size) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_SEARCH, adminId);
        Page<Restaurant> restaurants = repository.search(
                SearchTerms.escapeLike(Objects.requireNonNullElse(query, "").strip()),
                status == null ? null : status.name(),
                PageRequest.of(page, size));
        return toPage(restaurants);
    }

    @Transactional
    RestaurantResponse create(UUID adminId, CreateRestaurantRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        RestaurantDetails details = request.toDetails();
        CityInfo city = cityLookup.require(details.cityId());
        Cuisine cuisine = requireCuisine(details.cuisineId());
        if (repository.existsSame(details.name(), details.address(), details.cityId())) {
            throw duplicate();
        }
        Restaurant restaurant = save(Restaurant.create(details));
        log.info("Restaurante cadastrado: restaurantId={} adminId={}", restaurant.getId(), adminId);
        return RestaurantResponse.from(restaurant, city, cuisine);
    }

    @Transactional
    RestaurantResponse update(UUID adminId, UUID restaurantId, UpdateRestaurantRequest request) {
        rateLimiter.acquire(RateLimitPolicy.RESTAURANT_WRITE, adminId);
        Restaurant restaurant = repository.findRestaurant(restaurantId)
                .orElseThrow(() -> new ApiException(ErrorType.RESOURCE_NOT_FOUND, "Restaurante não encontrado"));
        RestaurantDetails details = request.applyTo(restaurant.details());
        CityInfo city = cityLookup.require(details.cityId());
        Cuisine cuisine = requireCuisine(details.cuisineId());
        if (repository.existsSameOtherThan(details.name(), details.address(), details.cityId(), restaurantId)) {
            throw duplicate();
        }
        restaurant.change(details);
        Restaurant saved = save(restaurant);
        log.info("Restaurante alterado: restaurantId={} adminId={}", restaurantId, adminId);
        return RestaurantResponse.from(saved, city, cuisine);
    }

    private Cuisine requireCuisine(Short cuisineId) {
        return cuisineRepository.findCuisine(cuisineId)
                .orElseThrow(() -> new ApiException(ErrorType.BUSINESS_RULE, "Tipo de comida não encontrado"));
    }

    private Restaurant save(Restaurant restaurant) {
        try {
            return repository.saveAndFlush(restaurant);
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && DUPLICATE_INDEX.equals(violation.getConstraintName())) {
                throw duplicate();
            }
            throw ex;
        }
    }

    private ApiException duplicate() {
        return new ApiException(ErrorType.CONFLICT, "Já existe um restaurante com esse nome e endereço nesta cidade");
    }

    private PageResponse<RestaurantResponse> toPage(Page<Restaurant> restaurants) {
        Map<Integer, CityInfo> cities = cityLookup.findAll(
                restaurants.stream().map(Restaurant::getCityId).collect(Collectors.toSet()));
        Map<Short, Cuisine> cuisines = cuisineRepository
                .findCuisines(restaurants.stream().map(Restaurant::getCuisineId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(Cuisine::getId, Function.identity()));
        return PageResponse.from(restaurants, restaurant -> RestaurantResponse.from(
                restaurant, cities.get(restaurant.getCityId()), cuisines.get(restaurant.getCuisineId())));
    }

}
