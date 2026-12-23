package br.com.tastebook.contas;

import br.com.tastebook.contas.domain.FollowCounts;
import br.com.tastebook.contas.domain.Profile;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ContasRepository extends JpaRepository<Profile, UUID> {

    @Query("select p from Profile p where p.id = :id")
    Optional<Profile> findProfile(@Param("id") UUID id);

    @Query("select p from Profile p where p.id in :ids")
    List<Profile> findProfiles(@Param("ids") Collection<UUID> ids);

    @Query("select count(p) > 0 from Profile p where p.id = :id")
    boolean existsProfile(@Param("id") UUID id);

    @Query("select p from Profile p where p.username = :username")
    Optional<Profile> findByUsername(@Param("username") String username);

    @Query("select count(p) > 0 from Profile p where p.username = :username")
    boolean existsByUsername(@Param("username") String username);

    @Query(value = """
            select (select count(*) from follows where followee_id = :id) as followers,
                   (select count(*) from follows where follower_id = :id) as following
            """, nativeQuery = true)
    FollowCounts countFollows(@Param("id") UUID id);

    @Query(value = """
            select exists (select 1 from user_roles where profile_id = :id and role = 'ADMIN')
            """, nativeQuery = true)
    boolean isAdmin(@Param("id") UUID id);

}
