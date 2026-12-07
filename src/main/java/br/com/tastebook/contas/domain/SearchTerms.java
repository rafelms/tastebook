package br.com.tastebook.contas.domain;

public final class SearchTerms {

    private SearchTerms() {
    }

    public static String escapeLike(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

}
