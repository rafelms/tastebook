package br.com.tastebook.restaurantes;

import br.com.tastebook.restaurantes.domain.Cuisine;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface CuisineRepository extends JpaRepository<Cuisine, Short> {

    @Query("select c from Cuisine c where c.id = :id")
    Optional<Cuisine> findCuisine(@Param("id") Short id);

    @Query("select c from Cuisine c where c.id in :ids")
    List<Cuisine> findCuisines(@Param("ids") Collection<Short> ids);

    @Query(value = """
            select * from public.cuisines
            order by (slug = 'outros'), public.normaliza(name), id
            """,
            countQuery = "select count(*) from public.cuisines",
            nativeQuery = true)
    Page<Cuisine> findPage(Pageable pageable);

}
