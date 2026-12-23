package br.com.tastebook.visitas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "dish_ratings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DishRating {

    public static final int SCORE_MIN = 0;
    public static final int SCORE_MAX = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "visit_id", nullable = false, updatable = false)
    private UUID visitId;

    @NotNull
    @Column(name = "dish_id", nullable = false, updatable = false)
    private UUID dishId;

    @Min(SCORE_MIN)
    @Max(SCORE_MAX)
    private Short score;

    @Column(nullable = false)
    private short position;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public static DishRating create(UUID visitId, UUID dishId, Integer score, int position) {
        DishRating rating = new DishRating();
        rating.visitId = visitId;
        rating.dishId = dishId;
        rating.score = score == null ? null : score.shortValue();
        rating.position = (short) position;
        return rating;
    }

}
