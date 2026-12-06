package br.com.tastebook.contas;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID id(Jwt jwt) {
        return parse(jwt).orElseThrow(
                () -> new ApiException(ErrorType.FORBIDDEN, "Token sem identificador de usuário válido"));
    }

    public static Optional<UUID> parse(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(jwt.getSubject()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

}
