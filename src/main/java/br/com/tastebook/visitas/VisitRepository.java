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

    @Query(value = """
            select * from public.visits v
            where v.created_at <= :createdAt and (v.created_at < :createdAt or v.id < :id)
              and exists (select 1 from public.restaurants r
                          where r.id = v.restaurant_id and r.status = 'active')
            order by v.created_at desc, v.id desc
            limit :max
            """, nativeQuery = true)
    List<Visit> findVisibleBefore(
            @Param("createdAt") Instant createdAt, @Param("id") UUID id, @Param("max") int max);

}
