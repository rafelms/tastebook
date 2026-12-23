package br.com.tastebook.ratelimit;

import java.time.Duration;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RateLimitPolicy {

    PROFILE_WRITE(10, Duration.ofMinutes(1)),
    CITY_SEARCH(120, Duration.ofMinutes(1)),
    RESTAURANT_WRITE(30, Duration.ofMinutes(1)),
    RESTAURANT_SEARCH(120, Duration.ofMinutes(1)),
    RESTAURANT_PUBLIC_SEARCH(120, Duration.ofMinutes(1)),
    RESTAURANT_VIEW(120, Duration.ofMinutes(1)),
    VISIT_PUBLISH(10, Duration.ofHours(1)),
    DISH_LIST(120, Duration.ofMinutes(1)),
    DISH_RATINGS_LIST(120, Duration.ofMinutes(1)),
    RESTAURANT_VISITS_LIST(120, Duration.ofMinutes(1)),
    FEED_LIST(120, Duration.ofMinutes(1));

    private final long capacity;
    private final Duration period;

}
