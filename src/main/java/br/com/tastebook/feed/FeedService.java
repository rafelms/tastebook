package br.com.tastebook.feed;

import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.feed.dto.FeedItemResponse;
import br.com.tastebook.ratelimit.RateLimitPolicy;
import br.com.tastebook.ratelimit.RateLimiter;
import br.com.tastebook.visitas.VisitTimeline;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class FeedService {

    private final VisitTimeline timeline;
    private final RateLimiter rateLimiter;

    CursorPage<FeedItemResponse> latest(UUID userId, String cursor, int size) {
        rateLimiter.acquire(RateLimitPolicy.FEED_LIST, userId);
        return timeline.latest(cursor, size).map(FeedItemResponse::from);
    }

}
