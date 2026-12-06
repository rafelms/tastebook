package br.com.tastebook.contas;

import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.ProfileResponse;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import br.com.tastebook.contas.dto.UsernameAvailabilityResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
class ContasController {

    private static final int USERNAME_INPUT_MAX = 40;
    private static final URI MY_PROFILE = URI.create("/api/me");

    private final ContasService service;

    @GetMapping("/me")
    ProfileResponse getMine(@AuthenticationPrincipal Jwt jwt) {
        return service.getMine(CurrentUser.id(jwt));
    }

    @PostMapping("/me")
    ResponseEntity<ProfileResponse> create(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateProfileRequest request) {
        ProfileResponse created = service.create(CurrentUser.id(jwt), request);
        return ResponseEntity.created(MY_PROFILE).body(created);
    }

    @PatchMapping("/me")
    ProfileResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        return service.update(CurrentUser.id(jwt), request);
    }

    @GetMapping("/profiles/username-availability")
    UsernameAvailabilityResponse checkUsernameAvailability(
            @RequestParam @NotBlank @Size(max = USERNAME_INPUT_MAX) String username) {
        return service.checkAvailability(username);
    }

    @GetMapping("/profiles/{username}")
    ProfileResponse getByUsername(@PathVariable @Size(max = USERNAME_INPUT_MAX) String username) {
        return service.getByUsername(username);
    }

}
