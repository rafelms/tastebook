package br.com.tastebook.restaurantes.domain;

import br.com.tastebook.comum.SafeText;
import br.com.tastebook.comum.VisibleText;
import br.com.tastebook.localidades.CityInfo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "restaurants")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Restaurant {

    public static final int NAME_MAX = 120;
    public static final int ADDRESS_MAX = 200;
    public static final int NEIGHBORHOOD_MAX = 80;
    public static final String LAT_MIN = "-90";
    public static final String LAT_MAX = "90";
    public static final String LNG_MIN = "-180";
    public static final String LNG_MAX = "180";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @VisibleText
    @SafeText
    @Size(max = NAME_MAX)
    @Column(nullable = false)
    private String name;

    @NotBlank
    @VisibleText
    @SafeText
    @Size(max = ADDRESS_MAX)
    @Column(nullable = false)
    private String address;

    @NotBlank
    @VisibleText
    @SafeText
    @Size(max = NEIGHBORHOOD_MAX)
    @Column(nullable = false)
    private String neighborhood;

    @Pattern(regexp = PostalCode.PATTERN, message = PostalCode.MESSAGE)
    @Column(name = "postal_code")
    private String postalCode;

    @NotNull
    @Min(CityInfo.IBGE_CODE_MIN)
    @Max(CityInfo.IBGE_CODE_MAX)
    @Column(name = "city_id", nullable = false)
    private Integer cityId;

    @NotNull
    @Column(name = "cuisine_id", nullable = false)
    private Short cuisineId;

    @NotNull
    @DecimalMin(LAT_MIN)
    @DecimalMax(LAT_MAX)
    @Column(nullable = false)
    private Double lat;

    @NotNull
    @DecimalMin(LNG_MIN)
    @DecimalMax(LNG_MAX)
    @Column(nullable = false)
    private Double lng;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false)
    private RestaurantStatus status;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    public static Restaurant create(RestaurantDetails details) {
        Restaurant restaurant = new Restaurant();
        restaurant.change(details);
        return restaurant;
    }

    public void change(RestaurantDetails details) {
        this.name = details.name();
        this.address = details.address();
        this.neighborhood = details.neighborhood();
        this.postalCode = details.postalCode();
        this.cityId = details.cityId();
        this.cuisineId = details.cuisineId();
        this.lat = details.lat();
        this.lng = details.lng();
        this.status = details.status();
    }

    public RestaurantDetails details() {
        return new RestaurantDetails(name, address, neighborhood, postalCode, cityId, cuisineId, lat, lng, status);
    }

}
