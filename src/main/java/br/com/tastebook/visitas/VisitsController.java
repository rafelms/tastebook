package br.com.tastebook.visitas;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.visitas.docs.VisitsApi;
import br.com.tastebook.visitas.dto.CreateVisitRequest;
import br.com.tastebook.visitas.dto.VisitResponse;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/visits")
@RequiredArgsConstructor
class VisitsController implements VisitsApi {

    private final VisitsService service;

    @Override
    @PostMapping
    public ResponseEntity<VisitResponse> publish(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CreateVisitRequest request) {
        VisitResponse published = service.publish(CurrentUser.id(jwt), request);
        return ResponseEntity.created(URI.create("/api/visits/" + published.id())).body(published);
    }

}
