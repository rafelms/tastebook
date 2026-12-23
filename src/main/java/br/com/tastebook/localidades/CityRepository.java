package br.com.tastebook.localidades;

import br.com.tastebook.localidades.domain.City;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CityRepository extends JpaRepository<City, Integer> {

    @Query("select c from City c where c.id = :id")
    Optional<City> findCity(@Param("id") Integer id);

    @Query("select c from City c where c.id in :ids")
    List<City> findCities(@Param("ids") Collection<Integer> ids);

    @Query(value = """
            select * from public.cities
            where public.normaliza(name) like '%' || public.normaliza(:term) || '%' escape '\\'
            order by public.normaliza(name) like public.normaliza(:term) || '%' escape '\\' desc, name, state
            """,
            countQuery = """
            select count(*) from public.cities
            where public.normaliza(name) like '%' || public.normaliza(:term) || '%' escape '\\'
            """,
            nativeQuery = true)
    Page<City> search(@Param("term") String escapedTerm, Pageable pageable);

}
