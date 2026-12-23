package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.Restaurant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RestaurantRepository extends JpaRepository<Restaurant, UUID> {

    @Query("select r from Restaurant r where r.id = :id")
    Optional<Restaurant> findRestaurant(@Param("id") UUID id);

    @Query(value = """
            select * from public.restaurants
            where public.normaliza(name || ' ' || neighborhood)
                    like '%' || public.normaliza(:term) || '%' escape '\\'
              and (cast(:status as text) is null
                    or status = cast(cast(:status as text) as public.restaurant_status))
            order by public.normaliza(name), id
            """,
            countQuery = """
            select count(*) from public.restaurants
            where public.normaliza(name || ' ' || neighborhood)
                    like '%' || public.normaliza(:term) || '%' escape '\\'
              and (cast(:status as text) is null
                    or status = cast(cast(:status as text) as public.restaurant_status))
            """,
            nativeQuery = true)
    Page<Restaurant> search(@Param("term") String escapedTerm, @Param("status") String status, Pageable pageable);

    @Query(value = """
            select exists (select 1 from public.restaurants
                           where public.normaliza(name) = public.normaliza(:name)
                             and public.normaliza(address) = public.normaliza(:address)
                             and city_id = :cityId)
            """, nativeQuery = true)
    boolean existsSame(@Param("name") String name, @Param("address") String address, @Param("cityId") Integer cityId);

    @Query(value = """
            select exists (select 1 from public.restaurants
                           where public.normaliza(name) = public.normaliza(:name)
                             and public.normaliza(address) = public.normaliza(:address)
                             and city_id = :cityId
                             and id <> :ignoredId)
            """, nativeQuery = true)
    boolean existsSameOtherThan(
            @Param("name") String name,
            @Param("address") String address,
            @Param("cityId") Integer cityId,
            @Param("ignoredId") UUID ignoredId);

}
