package br.com.tastebook.unit.contas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.tastebook.contas.domain.ProfileInputs;
import br.com.tastebook.contas.dto.CreateProfileRequest;
import br.com.tastebook.contas.dto.UpdateProfileRequest;
import org.junit.jupiter.api.Test;

class ProfileInputsTest {

    @Test
    void usernameIsStrippedAndLowercased() {
        assertThat(ProfileInputs.normalizeUsername("  Ana.Silva_1 ")).isEqualTo("ana.silva_1");
        assertThat(ProfileInputs.normalizeUsername(null)).isNull();
    }

    @Test
    void usernameFormatAcceptsOnlyLowercaseLettersDigitsUnderscoreAndDot() {
        assertThat(ProfileInputs.isValidUsername("ana.silva_1")).isTrue();
        assertThat(ProfileInputs.isValidUsername("an")).isFalse();
        assertThat(ProfileInputs.isValidUsername("a".repeat(31))).isFalse();
        assertThat(ProfileInputs.isValidUsername("ana silva")).isFalse();
        assertThat(ProfileInputs.isValidUsername("ana-silva")).isFalse();
        assertThat(ProfileInputs.isValidUsername("joão")).isFalse();
        assertThat(ProfileInputs.isValidUsername(null)).isFalse();
    }

    @Test
    void blankOptionalTextBecomesNull() {
        assertThat(ProfileInputs.stripToNull("   ")).isNull();
        assertThat(ProfileInputs.stripToNull(" Palmas ")).isEqualTo("Palmas");
    }

    @Test
    void createRequestNormalizesItsFields() {
        CreateProfileRequest request = new CreateProfileRequest(" Ana ", "  Ana Maria ", "  ", 3);

        assertThat(request.username()).isEqualTo("ana");
        assertThat(request.displayName()).isEqualTo("Ana Maria");
        assertThat(request.city()).isNull();
    }

    @Test
    void updateRequestKeepsEmptyCitySoItCanBeCleared() {
        UpdateProfileRequest request = new UpdateProfileRequest(" Ana ", "  ", null);

        assertThat(request.displayName()).isEqualTo("Ana");
        assertThat(request.city()).isEmpty();
    }

}
