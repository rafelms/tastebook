package br.com.tastebook.ratelimit;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import io.github.bucket4j.Bucket;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RateLimiter {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public void acquire(RateLimitPolicy policy, UUID userId) {
        if (!bucketFor(policy, userId).tryConsume(1)) {
            log.warn("Limite de requisições atingido: policy={} userId={}", policy, userId);
            throw new ApiException(ErrorType.TOO_MANY_REQUESTS, "Muitas requisições. Tente de novo em instantes");
        }
    }

    private Bucket bucketFor(RateLimitPolicy policy, UUID userId) {
        return buckets.computeIfAbsent(policy.name() + ":" + userId, key -> newBucket(policy));
    }

    private Bucket newBucket(RateLimitPolicy policy) {
        return Bucket.builder()
                .addLimit(limit -> limit.capacity(policy.getCapacity())
                        .refillGreedy(policy.getCapacity(), policy.getPeriod()))
                .build();
    }

}
