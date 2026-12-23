package br.com.tastebook.visitas.internal;

import br.com.tastebook.comum.PlainText;
import java.util.Set;
import java.util.regex.Pattern;

public final class DishNames {

    private static final int ZERO_WIDTH_JOINER = 0x200D;
    private static final int EMOJI_PRESENTATION_SELECTOR = 0xFE0F;
    private static final int KEYCAP = 0x20E3;
    private static final int LAST_ASCII = 0x7F;
    private static final Set<Integer> INVISIBLE =
            Set.of(0x00AD, 0x061C, 0x180E, 0x200B, 0x200C, 0x200E, 0x200F, 0x2060, 0x2061, 0x2062, 0x2063, 0x2064,
                    0xFEFF);
    private static final int FIRST_VARIATION_SELECTOR = 0xFE00;
    private static final Pattern SPACES = Pattern.compile(" {2,}");

    private DishNames() {
    }

    public static String clean(String raw) {
        if (raw == null || raw.codePoints().anyMatch(codePoint -> PlainText.isForbidden(codePoint, false))) {
            return raw;
        }
        int[] visible = raw.codePoints()
                .filter(codePoint -> !isAlwaysRemoved(codePoint))
                .map(codePoint -> Character.getType(codePoint) == Character.SPACE_SEPARATOR ? ' ' : codePoint)
                .toArray();
        return SPACES.matcher(keepOnlyEmojiJoiners(visible)).replaceAll(" ").strip();
    }

    private static boolean isAlwaysRemoved(int codePoint) {
        return INVISIBLE.contains(codePoint)
                || codePoint >= FIRST_VARIATION_SELECTOR && codePoint < EMOJI_PRESENTATION_SELECTOR;
    }

    private static String keepOnlyEmojiJoiners(int[] codePoints) {
        StringBuilder name = new StringBuilder();
        int previous = ' ';
        for (int index = 0; index < codePoints.length; index++) {
            int current = codePoints[index];
            int next = index + 1 < codePoints.length ? codePoints[index + 1] : ' ';
            if (belongsToName(previous, current, next)) {
                name.appendCodePoint(current);
                previous = current;
            }
        }
        return name.toString();
    }

    private static boolean belongsToName(int previous, int current, int next) {
        return switch (current) {
            case ZERO_WIDTH_JOINER -> joinsEmojis(previous, next);
            case EMOJI_PRESENTATION_SELECTOR -> changesPresentation(previous, next);
            default -> true;
        };
    }

    private static boolean joinsEmojis(int previous, int next) {
        boolean afterEmoji = previous == EMOJI_PRESENTATION_SELECTOR
                || Character.isExtendedPictographic(previous)
                || Character.isEmojiModifier(previous);
        return afterEmoji && Character.isExtendedPictographic(next);
    }

    private static boolean changesPresentation(int previous, int next) {
        return Character.isEmoji(previous)
                && !Character.isEmojiPresentation(previous)
                && (previous > LAST_ASCII || next == KEYCAP);
    }

}
