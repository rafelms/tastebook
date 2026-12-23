package br.com.tastebook.visitas.domain;

import br.com.tastebook.comum.SafeText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "visits")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Visit {

    public static final int STARS_MIN = 1;
    public static final int STARS_MAX = 5;
    public static final int COMMENT_MAX = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;

    @NotNull
    @Column(name = "restaurant_id", nullable = false, updatable = false)
    private UUID restaurantId;

    @Min(STARS_MIN)
    @Max(STARS_MAX)
    @Column(nullable = false)
    private short stars;

    @NotBlank
    @SafeText(multiline = true)
    @Size(max = COMMENT_MAX)
    @Column(length = COMMENT_MAX)
    private String comment;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public static Visit create(UUID authorId, UUID restaurantId, int stars, String comment) {
        Visit visit = new Visit();
        visit.authorId = authorId;
        visit.restaurantId = restaurantId;
        visit.stars = (short) stars;
        visit.comment = comment;
        return visit;
    }

}
