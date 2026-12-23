package br.com.tastebook.restaurantes.domain;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "dishes")
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dish {

    public static final int NAME_MAX = 80;

    @Id
    private UUID id;

    @Column(name = "restaurant_id", nullable = false)
    private UUID restaurantId;

    @NotBlank
    @VisibleText
    @SafeText
    @Size(max = NAME_MAX)
    @Column(nullable = false)
    private String name;

    @Column(name = "added_by")
    private UUID addedBy;

}
