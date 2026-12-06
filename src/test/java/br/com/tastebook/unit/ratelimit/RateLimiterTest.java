package br.com.tastebook.unit.ratelimit;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import java.util.UUID;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private final RateLimiter rateLimiter = new RateLimiter();

    @Test
    void requestAboveCapacityIsRejectedWithTooManyRequests() {
        UUID userId = UUID.randomUUID();
        consumeWholeCapacity(userId);

        assertThatThrownBy(() -> rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getType())
                .isEqualTo(ErrorType.TOO_MANY_REQUESTS);
    }

    @Test
    void eachUserHasItsOwnLimit() {
        consumeWholeCapacity(UUID.randomUUID());

        assertThatCode(() -> rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, UUID.randomUUID()))
                .doesNotThrowAnyException();
    }

    private void consumeWholeCapacity(UUID userId) {
        LongStream.range(0, RateLimitPolicy.PROFILE_WRITE.getCapacity())
                .forEach(i -> rateLimiter.acquire(RateLimitPolicy.PROFILE_WRITE, userId));
    }

}
