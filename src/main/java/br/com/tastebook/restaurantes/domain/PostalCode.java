package br.com.tastebook.restaurantes.domain;

public final class PostalCode {

    public static final String PATTERN = "^(?!77000000$)\\d{8}$";
    public static final String DOCUMENTED_PATTERN = "^(?!77000-?000$)\\d{5}-?\\d{3}$";
    public static final String IMPORT_DOCUMENTED_PATTERN = "^\\d{5}-?\\d{3}$";
    public static final String MESSAGE = "deve ter 8 dígitos e não pode ser 77000000";

    private static final String WITH_OR_WITHOUT_HYPHEN = "\\d{5}-?\\d{3}";
    private static final String GENERIC = "77000000";

    private PostalCode() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String stripped = raw.strip();
        return stripped.matches(WITH_OR_WITHOUT_HYPHEN) ? stripped.replace("-", "") : raw;
    }

    public static String fromImport(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = normalize(raw);
        return GENERIC.equals(normalized) ? null : normalized;
    }

}
