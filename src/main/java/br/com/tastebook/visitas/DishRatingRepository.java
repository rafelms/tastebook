package br.com.tastebook.visitas;

import br.com.tastebook.visitas.domain.DishRating;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface DishRatingRepository extends JpaRepository<DishRating, UUID> {

    @Modifying
    @Query(value = """
            insert into public.dish_ratings (visit_id, dish_id, score, position)
            select :visitId, t.dish_id, t.score, t.position - 1
            from unnest(cast(:dishIds as uuid[]), cast(:scores as smallint[]))
                with ordinality as t(dish_id, score, position)
            """, nativeQuery = true)
    void insertAll(@Param("visitId") UUID visitId, @Param("dishIds") UUID[] dishIds, @Param("scores") Short[] scores);

}
