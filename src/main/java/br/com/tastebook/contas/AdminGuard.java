package br.com.tastebook.contas;

import br.com.tastebook.comum.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("adminGuard")
@RequiredArgsConstructor
public class AdminGuard {

    public static final String IS_ADMIN = "@adminGuard.isAdmin(authentication)";

    private final ContasRepository repository;

    @Transactional(readOnly = true)
    public boolean isAdmin(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            return false;
        }
        return CurrentUser.parse(token.getToken())
                .map(repository::isAdmin)
                .orElse(false);
    }

}
