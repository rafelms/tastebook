package br.com.tastebook.integration.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.tastebook.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class MigrationsIntegrationTest {

    private static final List<String> DOMAIN_TABLES = List.of(
            "profiles", "user_roles", "follows", "blocks", "cuisines", "restaurants", "dishes",
            "want_to_go", "visits", "dish_ratings", "photos", "likes", "comments", "reports", "cities",
            "restaurant_candidates");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void allVersionedMigrationsAreApplied() {
        List<String> versions = jdbc.queryForList(
                "select version from flyway_schema_history where success order by installed_rank", String.class);

        assertThat(versions).containsExactly("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12");
    }

    @Test
    void everyDomainTableHasRowLevelSecurityEnabled() {
        List<String> tablesWithoutRls = jdbc.queryForList("""
                select c.relname from pg_class c
                join pg_namespace n on n.oid = c.relnamespace
                where n.nspname = 'public' and c.relkind = 'r'
                  and c.relname <> 'flyway_schema_history' and not c.relrowsecurity
                """, String.class);

        assertThat(tablesWithoutRls).isEmpty();
        assertThat(publicTables()).containsAll(DOMAIN_TABLES);
    }

    @Test
    void passportCuisinesAreSeeded() {
        Integer passportCuisines = jdbc.queryForObject(
                "select count(*) from cuisines where in_passport", Integer.class);

        assertThat(passportCuisines).isEqualTo(8);
    }

    @Test
    void newFoodTypesAreSeededOutsideThePassport() {
        Integer nonPassportCuisines = jdbc.queryForObject(
                "select count(*) from cuisines where not in_passport", Integer.class);

        assertThat(nonPassportCuisines).isEqualTo(9);
        assertThat(jdbc.queryForObject(
                "select count(*) from cuisines where slug = 'outros' and name = 'Outros' and not in_passport",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void dishNamesDifferingOnlyByCaseAccentAndSpacesAreTheSameDish() {
        UUID restaurantId = createRestaurant();
        createDish(restaurantId, "Lámen Tonkotsu");

        assertThatThrownBy(() -> createDish(restaurantId, "  lamen   tonkotsu "))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void restaurantWithSameNameAddressAndCityIsRejected() {
        createRestaurant();

        assertThatThrownBy(this::createRestaurant).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void restaurantAddressCannotBeBlank() {
        UUID restaurantId = createRestaurant();

        assertThatThrownBy(() -> jdbc.update("update restaurants set address = '  ' where id = ?", restaurantId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void profileCannotFollowItself() {
        UUID profileId = createProfile("ana");

        assertThatThrownBy(() -> jdbc.update(
                "insert into follows (follower_id, followee_id) values (?, ?)", profileId, profileId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void usernameMustFollowAllowedFormat() {
        assertThatThrownBy(() -> createProfile("Ana Maria"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void userRoleAcceptsOnlyKnownRoles() {
        UUID profileId = createProfile("equipe");
        jdbc.update("insert into user_roles (profile_id, role) values (?, 'ADMIN')", profileId);

        assertThatThrownBy(() -> jdbc.update(
                "insert into user_roles (profile_id, role) values (?, 'ROOT')", profileId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dishScoreMustBeBetweenZeroAndOneHundredTenths() {
        UUID visitId = createVisit(createProfile("bia"), createRestaurant());
        UUID dishId = createDish(jdbc.queryForObject(
                "select restaurant_id from visits where id = ?", UUID.class, visitId), "Pastel");

        assertThatThrownBy(() -> rateDish(visitId, dishId, 101))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dishAndRestaurantRatingsAreAveragesOfDishScores() {
        UUID restaurantId = createRestaurant();
        UUID dishId = createDish(restaurantId, "Tambaqui");
        rateDish(createVisit(createProfile("leo"), restaurantId), dishId, 95);
        rateDish(createVisit(createProfile("rui"), restaurantId), dishId, 80);

        BigDecimal dishRating = jdbc.queryForObject(
                "select rating from dish_stats where dish_id = ?", BigDecimal.class, dishId);
        BigDecimal restaurantRating = jdbc.queryForObject(
                "select rating from restaurant_stats where restaurant_id = ?", BigDecimal.class, restaurantId);

        assertThat(dishRating).isEqualByComparingTo("8.8");
        assertThat(restaurantRating).isEqualByComparingTo("8.8");
    }

    @Test
    void deletingAuthUserRemovesProfileAndItsVisitsButKeepsDishes() {
        UUID profileId = createProfile("caio");
        UUID restaurantId = createRestaurant();
        UUID dishId = createDish(restaurantId, "Paçoca", profileId);
        createVisit(profileId, restaurantId);

        jdbc.update("delete from auth.users where id = ?", profileId);

        assertThat(count("select count(*) from profiles where id = ?", profileId)).isZero();
        assertThat(count("select count(*) from visits where author_id = ?", profileId)).isZero();
        assertThat(count("select count(*) from dishes where id = ? and added_by is null", dishId)).isEqualTo(1);
    }

    private List<String> publicTables() {
        return jdbc.queryForList(
                "select tablename from pg_tables where schemaname = 'public'", String.class);
    }

    private UUID createProfile(String username) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into auth.users (id) values (?)", id);
        jdbc.update("insert into profiles (id, username, display_name) values (?, ?, ?)", id, username, username);
        return id;
    }

    private UUID createRestaurant() {
        return jdbc.queryForObject("""
                insert into restaurants (name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values ('Restaurante Teste', 'Quadra 104 Sul', 'Plano Diretor Sul', 1721000, -10.18, -48.33, 7)
                returning id
                """, UUID.class);
    }

    private UUID createDish(UUID restaurantId, String name) {
        return createDish(restaurantId, name, null);
    }

    private UUID createDish(UUID restaurantId, String name, UUID addedBy) {
        return jdbc.queryForObject(
                "insert into dishes (restaurant_id, name, added_by) values (?, ?, ?) returning id",
                UUID.class, restaurantId, name, addedBy);
    }

    private UUID createVisit(UUID authorId, UUID restaurantId) {
        return jdbc.queryForObject(
                "insert into visits (author_id, restaurant_id, stars) values (?, ?, 4) returning id",
                UUID.class, authorId, restaurantId);
    }

    private void rateDish(UUID visitId, UUID dishId, int score) {
        jdbc.update("insert into dish_ratings (visit_id, dish_id, score) values (?, ?, ?)", visitId, dishId, score);
    }

    private int count(String sql, UUID id) {
        return jdbc.queryForObject(sql, Integer.class, id);
    }

}
