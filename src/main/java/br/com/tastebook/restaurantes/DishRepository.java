package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.Dish;
import br.com.tastebook.restaurantes.domain.MenuDish;
import br.com.tastebook.restaurantes.domain.UpsertedDish;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Query("select d from Dish d where d.id in :ids")
    List<Dish> findDishes(@Param("ids") Collection<UUID> ids);

    @Query(value = """
            select exists (select 1 from public.dishes d
                           join public.restaurants r on r.id = d.restaurant_id
                           where d.id = :dishId and r.status = 'active')
            """, nativeQuery = true)
    boolean isInActiveRestaurant(@Param("dishId") UUID dishId);

    @Query(value = """
            select d.id as "id", d.name as "name", d.added_by as "addedBy",
                   s.rating as "rating", s.rating_count as "ratingCount"
            from public.dish_stats s
            join public.dishes d on d.id = s.dish_id
            where s.restaurant_id = :restaurantId
              and d.name_key like '%' || public.normaliza(:term) || '%' escape '\\'
            order by d.name_key like public.normaliza(:term) || '%' escape '\\' desc,
                     s.rating desc nulls last, s.rating_count desc, d.name_key, d.id
            """,
            countQuery = """
            select count(*) from public.dishes d
            where d.restaurant_id = :restaurantId
              and d.name_key like '%' || public.normaliza(:term) || '%' escape '\\'
            """,
            nativeQuery = true)
    Page<MenuDish> findMenu(
            @Param("restaurantId") UUID restaurantId, @Param("term") String escapedTerm, Pageable pageable);

}
