package br.com.tastebook.comum;

public final class SearchTerms {

    private SearchTerms() {
    }

    public static String escapeLike(String term) {
        return toPlainWildcards(term).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String toPlainWildcards(String term) {
        return term.replace('\uFF05', '%')
                .replace('\uFE6A', '%')
                .replace('\uFF3F', '_')
                .replace('\uFF3C', '\\')
                .replace('\uFE68', '\\')
                .replace('\u2216', '\\');
    }

}
