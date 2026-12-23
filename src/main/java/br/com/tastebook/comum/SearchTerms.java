package br.com.tastebook.comum;

import java.util.regex.Pattern;

public final class SearchTerms {

    private static final Pattern REMOVED_BY_NORMALIZATION =
            Pattern.compile("[\\u0300-\\u0362\\u20DD-\\u20E0\\u20E2-\\u20E4]");

    private static final int NEXT_LINE = 0x85;

    private SearchTerms() {
    }

    public static int significantLength(String term) {
        return (int) REMOVED_BY_NORMALIZATION.matcher(term).replaceAll("")
                .codePoints()
                .filter(codePoint -> !isSpace(codePoint))
                .count();
    }

    private static boolean isSpace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) || codePoint == NEXT_LINE;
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
