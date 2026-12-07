package br.com.tastebook.contas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

@Schema(description = "Página de resultados numerada")
public record PageResponse<T>(
        @Schema(description = "Itens da página")
        List<T> items,

        @Schema(description = "Número da página, a partir de 0", example = "0")
        int page,

        @Schema(description = "Tamanho da página", example = "20")
        int size,

        @Schema(description = "Total de itens em todas as páginas", example = "2")
        long totalItems,

        @Schema(description = "Total de páginas", example = "1")
        int totalPages) {

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

}
