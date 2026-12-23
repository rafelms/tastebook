package br.com.tastebook.visitas;

import java.util.UUID;

public record VisitDishInfo(UUID id, String name, Integer score) {
}
