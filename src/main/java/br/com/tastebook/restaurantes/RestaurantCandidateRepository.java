package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RestaurantCandidateRepository extends JpaRepository<RestaurantCandidate, UUID> {

    @Modifying
    @Query(value = """
            insert into public.restaurant_candidates
                (source, source_id, name, address, neighborhood, city_id, cuisine_id, lat, lng, confidence)
            values (:source, :sourceId, :name, :address, :neighborhood, :cityId, :cuisineId, :lat, :lng, :confidence)
            on conflict (source, source_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("source") String source,
            @Param("sourceId") String sourceId,
            @Param("name") String name,
            @Param("address") String address,
            @Param("neighborhood") String neighborhood,
            @Param("cityId") Integer cityId,
            @Param("cuisineId") Short cuisineId,
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("confidence") BigDecimal confidence);

}
