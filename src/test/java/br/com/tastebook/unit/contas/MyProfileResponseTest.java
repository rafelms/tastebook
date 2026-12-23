package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.dto.MyProfileResponse;
import br.com.tastebook.contas.dto.ProfileResponse;
import org.junit.jupiter.api.Test;

class MyProfileResponseTest {

    @Test
    void keepsPublicFieldsAndAddsTheAdminFlag() {
        ProfileResponse profile = new ProfileResponse("ana", "Ana", null, 2, 3, 4);

        assertThat(MyProfileResponse.from(profile, true))
                .isEqualTo(new MyProfileResponse("ana", "Ana", null, 2, 3, 4, true));
    }

}
