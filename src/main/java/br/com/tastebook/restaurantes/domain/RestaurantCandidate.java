package br.com.tastebook.restaurantes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "restaurant_candidates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RestaurantCandidate {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CandidateSource source;

    @Column(name = "source_id", nullable = false)
    private String sourceId;

    @Column(nullable = false)
    private String name;

    private String address;

    private String neighborhood;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "city_id", nullable = false)
    private Integer cityId;

    @Column(name = "cuisine_id", nullable = false)
    private Short cuisineId;

    @Column(nullable = false)
    private Double lat;

    @Column(nullable = false)
    private Double lng;

    @Column(nullable = false)
    private BigDecimal confidence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CandidateStatus status;

    @Column(name = "restaurant_id")
    private UUID restaurantId;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    public void correct(CandidateCorrection correction) {
        name = correction.name() == null ? name : correction.name();
        address = correction.address() == null ? address : correction.address();
        neighborhood = correction.neighborhood() == null ? neighborhood : correction.neighborhood();
        postalCode = correction.postalCode() == null ? postalCode : correction.postalCode();
        cityId = correction.cityId() == null ? cityId : correction.cityId();
        cuisineId = correction.cuisineId() == null ? cuisineId : correction.cuisineId();
        lat = correction.lat() == null ? lat : correction.lat();
        lng = correction.lng() == null ? lng : correction.lng();
    }

    public void changeNeighborhood(String value) {
        neighborhood = value;
    }

    public void changeCuisine(Short value) {
        cuisineId = value;
    }

    public void approve(UUID generatedRestaurantId) {
        status = CandidateStatus.approved;
        restaurantId = generatedRestaurantId;
    }

    public void discard() {
        status = CandidateStatus.discarded;
    }

    public void restore() {
        status = CandidateStatus.pending;
    }

    public boolean isPending() {
        return status == CandidateStatus.pending;
    }

    public boolean isDiscarded() {
        return status == CandidateStatus.discarded;
    }

}
