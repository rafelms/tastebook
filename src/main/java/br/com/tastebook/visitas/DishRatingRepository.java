package br.com.tastebook.visitas;

import br.com.tastebook.visitas.domain.DishRating;
import br.com.tastebook.visitas.domain.RatedDish;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface DishRatingRepository extends JpaRepository<DishRating, UUID> {

    @Query("select r from DishRating r where r.visitId in :visitIds order by r.visitId, r.position")
    List<DishRating> findByVisits(@Param("visitIds") Collection<UUID> visitIds);

    @Query("""
            select new br.com.tastebook.visitas.domain.RatedDish(
                r.id, r.visitId, v.authorId, r.score, v.comment, r.createdAt)
            from DishRating r join Visit v on v.id = r.visitId
            where r.dishId = :dishId and r.score is not null
              and r.createdAt <= :createdAt and (r.createdAt < :createdAt or r.id < :id)
            order by r.createdAt desc, r.id desc
            """)
    List<RatedDish> findRatedBefore(
            @Param("dishId") UUID dishId,
            @Param("createdAt") Instant createdAt,
            @Param("id") UUID id,
            Limit limit);

    @Modifying
    @Query(value = """
            insert into public.dish_ratings (visit_id, dish_id, score, position)
            select :visitId, t.dish_id, t.score, t.position - 1
            from unnest(cast(:dishIds as uuid[]), cast(:scores as smallint[]))
                with ordinality as t(dish_id, score, position)
            """, nativeQuery = true)
    void insertAll(@Param("visitId") UUID visitId, @Param("dishIds") UUID[] dishIds, @Param("scores") Short[] scores);

}
