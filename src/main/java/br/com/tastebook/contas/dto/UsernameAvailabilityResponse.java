package br.com.tastebook.contas.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado da verificação de @usuário")
public record UsernameAvailabilityResponse(
        @Schema(description = "true se o @usuário está livre", example = "true")
        boolean available) {
}
