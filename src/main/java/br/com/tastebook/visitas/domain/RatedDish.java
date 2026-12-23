package br.com.tastebook.visitas.domain;

import java.time.Instant;
import java.util.UUID;

public record RatedDish(UUID id, UUID visitId, UUID authorId, Short score, String comment, Instant createdAt) {
}
