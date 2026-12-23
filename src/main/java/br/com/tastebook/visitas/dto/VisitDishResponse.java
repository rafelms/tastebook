package br.com.tastebook.visitas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Prato avaliado")
public record VisitDishResponse(
        @Schema(description = "Identificador do prato")
        UUID id,

        @Schema(description = "Nome do prato no cardápio", example = "Temaki de salmão")
        String name,

        @Schema(description = "Nota em décimos; nula sem nota", example = "95")
        Integer score) {
}
