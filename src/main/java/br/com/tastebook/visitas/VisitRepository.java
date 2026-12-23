package br.com.tastebook.visitas;

import br.com.tastebook.visitas.domain.Visit;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface VisitRepository extends JpaRepository<Visit, UUID> {

    @Query("""
            select v from Visit v
            where v.restaurantId = :restaurantId
              and v.createdAt <= :createdAt and (v.createdAt < :createdAt or v.id < :id)
            order by v.createdAt desc, v.id desc
            """)
    List<Visit> findByRestaurantBefore(
            @Param("restaurantId") UUID restaurantId,
            @Param("createdAt") Instant createdAt,
            @Param("id") UUID id,
            Limit limit);

}
