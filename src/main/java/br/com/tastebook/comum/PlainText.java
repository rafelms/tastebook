package br.com.tastebook.comum;

import java.util.Set;
import java.util.function.IntPredicate;

public final class PlainText {

    private static final Set<Integer> BLANK_GLYPHS = Set.of(0x115F, 0x1160, 0x2800, 0x3164, 0xFFA0);
    private static final int FIRST_EMBEDDING = 0x202A;
    private static final int LAST_OVERRIDE = 0x202E;
    private static final int FIRST_ISOLATE = 0x2066;
    private static final int LAST_DEPRECATED_FORMAT = 0x206F;

    private PlainText() {
    }

    public static String strip(String raw) {
        return stripUnlessForbidden(raw, codePoint -> isForbidden(codePoint, false));
    }

    public static String stripMultiline(String raw) {
        return raw == null ? null
                : stripUnlessForbidden(raw.replace("\r\n", "\n"), codePoint -> isForbidden(codePoint, true));
    }

    public static boolean isForbidden(int codePoint, boolean multiline) {
        if (multiline && codePoint == '\n') {
            return false;
        }
        return switch (Character.getType(codePoint)) {
            case Character.CONTROL, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
                    Character.SURROGATE -> true;
            default -> codePoint >= FIRST_EMBEDDING && codePoint <= LAST_OVERRIDE
                    || codePoint >= FIRST_ISOLATE && codePoint <= LAST_DEPRECATED_FORMAT;
        };
    }

    public static boolean hasVisibleCharacter(String value) {
        return value.codePoints().anyMatch(PlainText::isVisible);
    }

    private static String stripUnlessForbidden(String raw, IntPredicate forbidden) {
        if (raw == null || raw.codePoints().anyMatch(forbidden)) {
            return raw;
        }
        return raw.strip();
    }

    private static boolean isVisible(int codePoint) {
        return !BLANK_GLYPHS.contains(codePoint) && switch (Character.getType(codePoint)) {
            case Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
                    Character.CONTROL, Character.FORMAT, Character.NON_SPACING_MARK, Character.ENCLOSING_MARK,
                    Character.SURROGATE -> false;
            default -> true;
        };
    }

}
