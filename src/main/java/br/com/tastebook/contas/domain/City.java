package br.com.tastebook.contas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "cities")
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class City {

    public static final int IBGE_CODE_MIN = 1_000_000;
    public static final int IBGE_CODE_MAX = 9_999_999;

    @Id
    private Integer id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 2)
    private String state;

    public static City of(int id, String name, String state) {
        City city = new City();
        city.id = id;
        city.name = name;
        city.state = state;
        return city;
    }

}
