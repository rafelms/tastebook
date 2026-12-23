package br.com.tastebook.restaurantes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "cuisines")
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Cuisine {

    @Id
    private Short id;

    @Column(nullable = false)
    private String slug;

    @Column(nullable = false)
    private String name;

}
