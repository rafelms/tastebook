package br.com.tastebook.feed;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.comum.CursorPage;
import br.com.tastebook.feed.docs.FeedApi;
import br.com.tastebook.feed.dto.FeedItemResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
class FeedController implements FeedApi {

    private final FeedService service;

    @Override
    @GetMapping
    public CursorPage<FeedItemResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int size) {
        return service.latest(CurrentUser.id(jwt), cursor, size);
    }

}
