package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.contas.CurrentUser;
import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class CurrentUserTest {

    @Test
    void readsUserIdFromSubject() {
        UUID id = UUID.randomUUID();

        assertThat(CurrentUser.id(jwtWithSubject(id.toString()))).isEqualTo(id);
    }

    @Test
    void subjectThatIsNotUuidIsRejectedAsForbidden() {
        assertThatThrownBy(() -> CurrentUser.id(jwtWithSubject("not-a-uuid")))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getType())
                .isEqualTo(ErrorType.FORBIDDEN);
    }

    private Jwt jwtWithSubject(String subject) {
        return Jwt.withTokenValue("token").header("alg", "none").subject(subject).build();
    }

}
