package br.com.tastebook.integration.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

class CepMigrationIntegrationTest {

    private final PostgreSQLContainer postgres =
            new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));

    private JdbcTemplate jdbc;
    private UUID restaurantId;

    @BeforeEach
    void migrateUntilPreviousVersionAndInsertExistingRows() {
        postgres.start();
        jdbc = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        flyway(MigrationVersion.fromVersion("11")).migrate();
        restaurantId = jdbc.queryForObject("""
                insert into restaurants (name, address, neighborhood, city_id, lat, lng, cuisine_id)
                values ('Antigo', 'Rua 1', 'Centro', 1721000, -10, -48, 1)
                returning id
                """, UUID.class);
        jdbc.update("""
                insert into restaurant_candidates (source, source_id, name, city_id, cuisine_id, lat, lng, confidence)
                values ('overture', 'antigo-1', 'Candidato antigo', 1721000, 9, -10, -48, 0.9)
                """);
    }

    @AfterEach
    void stopDatabase() {
        postgres.stop();
    }

    @Test
    void existingRestaurantsAndCandidatesKeepWorkingWithoutPostalCode() {
        flyway(MigrationVersion.LATEST).migrate();

        assertThat(jdbc.queryForObject("select postal_code from restaurants where id = ?", String.class, restaurantId))
                .isNull();
        assertThat(jdbc.queryForObject(
                "select count(*) from restaurant_candidates where postal_code is null and restaurant_id is null",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void postalCodeMustHaveEightDigitsAndNotBeTheGenericOne() {
        flyway(MigrationVersion.LATEST).migrate();

        assertThatThrownBy(() -> jdbc.update("update restaurants set postal_code = '77000000'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update restaurants set postal_code = '7700-000'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update restaurants set postal_code = '7700100'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("update restaurants set postal_code = '77001000'");
    }

    @Test
    void approvedCandidateNeedsItsRestaurantAndTheRestaurantLinksOnlyOneCandidate() {
        flyway(MigrationVersion.LATEST).migrate();

        assertThatThrownBy(() -> jdbc.update("update restaurant_candidates set status = 'approved'"))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("""
                insert into restaurant_candidates (source, source_id, name, city_id, cuisine_id, lat, lng, confidence,
                    status, restaurant_id)
                values ('overture', 'novo-1', 'Novo', 1721000, 9, -10, -48, 0.9, 'approved', ?)
                """, restaurantId);
        assertThatThrownBy(() -> jdbc.update("""
                insert into restaurant_candidates (source, source_id, name, city_id, cuisine_id, lat, lng, confidence,
                    status, restaurant_id)
                values ('overture', 'novo-2', 'Novo', 1721000, 9, -10, -48, 0.9, 'approved', ?)
                """, restaurantId)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private Flyway flyway(MigrationVersion target) {
        return Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration", "classpath:db/local")
                .target(target)
                .load();
    }

}
