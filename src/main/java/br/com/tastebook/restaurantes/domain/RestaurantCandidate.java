package br.com.tastebook.restaurantes.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "restaurant_candidates")
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RestaurantCandidate {

    @Id
    private UUID id;

}
