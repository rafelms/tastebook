package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.RestaurantCandidate;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface RestaurantCandidateRepository extends JpaRepository<RestaurantCandidate, UUID> {

    @Modifying
    @Query(value = """
            insert into public.restaurant_candidates
                (source, source_id, name, address, neighborhood, postal_code, city_id, cuisine_id, lat, lng, confidence)
            values (:source, :sourceId, :name, :address, :neighborhood, :postalCode, :cityId, :cuisineId, :lat, :lng,
                    :confidence)
            on conflict (source, source_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("source") String source,
            @Param("sourceId") String sourceId,
            @Param("name") String name,
            @Param("address") String address,
            @Param("neighborhood") String neighborhood,
            @Param("postalCode") String postalCode,
            @Param("cityId") Integer cityId,
            @Param("cuisineId") Short cuisineId,
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("confidence") BigDecimal confidence);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from RestaurantCandidate c where c.id = :id")
    Optional<RestaurantCandidate> findForUpdate(@Param("id") UUID id);

    @Query(value = """
            select * from public.restaurant_candidates c
            where public.normaliza(coalesce(c.name, '') || ' ' || coalesce(c.address, '') || ' '
                    || coalesce(c.neighborhood, ''))
                    like '%' || public.normaliza(:term) || '%' escape '\\'
              and (cast(:status as text) is null or c.status = cast(:status as text))
              and (cast(:cuisineId as smallint) is null or c.cuisine_id = cast(:cuisineId as smallint))
              and (cast(:missingNeighborhood as boolean) = false or c.neighborhood is null)
              and (cast(:missingPostalCode as boolean) = false or c.postal_code is null)
            order by public.normaliza(c.name), c.id
            """,
            countQuery = """
            select count(*) from public.restaurant_candidates c
            where public.normaliza(coalesce(c.name, '') || ' ' || coalesce(c.address, '') || ' '
                    || coalesce(c.neighborhood, ''))
                    like '%' || public.normaliza(:term) || '%' escape '\\'
              and (cast(:status as text) is null or c.status = cast(:status as text))
              and (cast(:cuisineId as smallint) is null or c.cuisine_id = cast(:cuisineId as smallint))
              and (cast(:missingNeighborhood as boolean) = false or c.neighborhood is null)
              and (cast(:missingPostalCode as boolean) = false or c.postal_code is null)
            """,
            nativeQuery = true)
    Page<RestaurantCandidate> search(
            @Param("term") String escapedTerm,
            @Param("status") String status,
            @Param("cuisineId") Short cuisineId,
            @Param("missingNeighborhood") boolean missingNeighborhood,
            @Param("missingPostalCode") boolean missingPostalCode,
            Pageable pageable);

    @Query(value = """
            select c.id as "id",
                   exists (select 1 from public.restaurants r
                           where public.normaliza(r.name) = public.normaliza(c.name)
                             and r.city_id = c.city_id
                             and r.id is distinct from c.restaurant_id) as "sameNameInCity",
                   exists (select 1 from public.restaurants r
                           where public.normaliza(r.name) = public.normaliza(c.name)
                             and public.normaliza(r.address) = public.normaliza(c.address)
                             and r.city_id = c.city_id
                             and r.id is distinct from c.restaurant_id) as "sameNameAndAddressInCity",
                   exists (select 1 from public.restaurant_candidates o
                           where o.id <> c.id
                             and o.status = 'pending'
                             and o.city_id = c.city_id
                             and public.normaliza(o.name) = public.normaliza(c.name)) as "sameNameCandidate"
            from public.restaurant_candidates c
            where c.id in (:ids)
            """, nativeQuery = true)
    List<RestaurantCandidateWarningRow> findWarnings(@Param("ids") Collection<UUID> ids);

}
