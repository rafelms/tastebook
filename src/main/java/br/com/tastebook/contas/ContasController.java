package br.com.tastebook.contas;

import br.com.tastebook.comum.CurrentUser;
import br.com.tastebook.contas.docs.ContasApi;
import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.MyProfileResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import br.com.tastebook.contas.dto.UsernameAvailabilityResponse;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class ContasController implements ContasApi {

    private static final URI MY_PROFILE = URI.create("/api/me");

    private final ContasService service;

    @Override
    @GetMapping("/me")
    public MyProfileResponse getMine(@AuthenticationPrincipal Jwt jwt) {
        return service.getMine(CurrentUser.id(jwt));
    }

    @Override
    @PostMapping("/me")
    public ResponseEntity<MyProfileResponse> create(
            @AuthenticationPrincipal Jwt jwt, @RequestBody CreateProfileRequest request) {
        MyProfileResponse created = service.create(CurrentUser.id(jwt), request);
        return ResponseEntity.created(MY_PROFILE).body(created);
    }

    @Override
    @PatchMapping("/me")
    public MyProfileResponse update(@AuthenticationPrincipal Jwt jwt, @RequestBody UpdateProfileRequest request) {
        return service.update(CurrentUser.id(jwt), request);
    }

    @Override
    @GetMapping("/profiles/username-availability")
    public UsernameAvailabilityResponse checkUsernameAvailability(@RequestParam String username) {
        return service.checkAvailability(username);
    }

    @Override
    @GetMapping("/profiles/{username}")
    public ProfileResponse getByUsername(@PathVariable String username) {
        return service.getByUsername(username);
    }

}
