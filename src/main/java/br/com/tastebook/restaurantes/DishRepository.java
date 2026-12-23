package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.Dish;
import br.com.tastebook.restaurantes.domain.UpsertedDish;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface DishRepository extends JpaRepository<Dish, UUID> {

    @Query(value = """
            select public.normaliza(t.name)
            from unnest(cast(:names as text[])) with ordinality as t(name, position)
            order by t.position
            """, nativeQuery = true)
    List<String> nameKeys(@Param("names") String[] names);

    @Query(value = """
            insert into public.dishes (restaurant_id, name, added_by)
            select :restaurantId, t.name, :addedBy
            from unnest(cast(:names as text[])) as t(name)
            order by public.normaliza(t.name)
            on conflict (restaurant_id, name_key) do update set name = public.dishes.name
            returning id as "id", name as "name", name_key as "nameKey"
            """, nativeQuery = true)
    List<UpsertedDish> findOrCreate(
            @Param("restaurantId") UUID restaurantId,
            @Param("names") String[] names,
            @Param("addedBy") UUID addedBy);

}
