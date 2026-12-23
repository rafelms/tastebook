package br.com.tastebook.comum;

import br.com.tastebook.exception.ApiException;
import br.com.tastebook.exception.ErrorType;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

public record Cursor(Instant createdAt, UUID id) {

    public static final int TEXT_MAX = 100;

    private static final int PAYLOAD_BYTES = 3 * Long.BYTES;
    private static final int CHECKSUM_BYTES = Long.BYTES;
    private static final long MICROS_PER_SECOND = 1_000_000;
    private static final Instant LAST_DATE = Instant.parse("9999-12-31T00:00:00Z");
    private static final Cursor START = new Cursor(LAST_DATE, new UUID(-1, -1));

    public static Cursor decode(String text, String scope) {
        if (text == null || text.isEmpty()) {
            return START;
        }
        byte[] bytes = bytesOf(text);
        if (bytes.length != PAYLOAD_BYTES + CHECKSUM_BYTES) {
            throw invalid();
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        long micros = buffer.getLong();
        Cursor cursor = new Cursor(
                Instant.EPOCH.plus(micros, ChronoUnit.MICROS), new UUID(buffer.getLong(), buffer.getLong()));
        if (micros < 0 || cursor.createdAt.isAfter(LAST_DATE) || !cursor.encode(scope).equals(text)) {
            throw invalid();
        }
        return cursor;
    }

    public String encode(String scope) {
        byte[] payload = ByteBuffer.allocate(PAYLOAD_BYTES)
                .putLong(createdAt.getEpochSecond() * MICROS_PER_SECOND + createdAt.getNano() / 1_000)
                .putLong(id.getMostSignificantBits())
                .putLong(id.getLeastSignificantBits())
                .array();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(ByteBuffer
                .allocate(PAYLOAD_BYTES + CHECKSUM_BYTES)
                .put(payload)
                .put(checksum(scope, payload), 0, CHECKSUM_BYTES)
                .array());
    }

    private static byte[] bytesOf(String text) {
        try {
            return Base64.getUrlDecoder().decode(text);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static byte[] checksum(String scope, byte[] payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(scope.getBytes(StandardCharsets.UTF_8));
            return digest.digest(payload);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static ApiException invalid() {
        return new ApiException(ErrorType.BAD_REQUEST, "Cursor inválido; volte ao começo da lista");
    }

}
