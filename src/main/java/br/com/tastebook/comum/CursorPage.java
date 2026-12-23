package br.com.tastebook.comum;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;

@Schema(description = "Página de resultados por cursor")
public record CursorPage<T>(
        @Schema(description = "Itens da página")
        List<T> items,

        @Schema(description = "Cursor da próxima página; nulo no fim")
        String nextCursor) {

    public static <E, T> CursorPage<T> from(
            List<E> fetched, int size, String scope, Function<E, Cursor> position,
            Function<List<E>, List<T>> mapper) {
        List<E> page = fetched.stream().limit(size).toList();
        String next = fetched.size() > size ? position.apply(page.getLast()).encode(scope) : null;
        return new CursorPage<>(mapper.apply(page), next);
    }

    public <R> CursorPage<R> map(Function<T, R> mapper) {
        return new CursorPage<>(items.stream().map(mapper).toList(), nextCursor);
    }

}
