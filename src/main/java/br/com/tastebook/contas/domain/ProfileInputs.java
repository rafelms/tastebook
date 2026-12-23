package br.com.tastebook.contas.domain;

import br.com.tastebook.comum.PlainText;
import java.util.Locale;

public final class ProfileInputs {

    public static final String USERNAME_PATTERN = "^[a-z0-9_.]{3,30}$";

    private ProfileInputs() {
    }

    public static String normalizeUsername(String raw) {
        return raw == null ? null : PlainText.strip(raw).toLowerCase(Locale.ROOT);
    }

    public static boolean isValidUsername(String username) {
        return username != null && username.matches(USERNAME_PATTERN);
    }

    public static String strip(String raw) {
        return PlainText.strip(raw);
    }

}
