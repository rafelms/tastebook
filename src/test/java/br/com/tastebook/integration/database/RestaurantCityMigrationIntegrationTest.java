package br.com.tastebook.integration.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

class RestaurantCityMigrationIntegrationTest {

    private final PostgreSQLContainer postgres =
            new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));

    private JdbcTemplate jdbc;

    @BeforeEach
    void migrateUntilPreviousVersion() {
        postgres.start();
        jdbc = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        flyway(MigrationVersion.fromVersion("8")).migrate();
    }

    @AfterEach
    void stopDatabase() {
        postgres.stop();
    }

    @Test
    void existingRestaurantKeepsItsCityById() {
        insertRestaurant("  sao  paulo ", "SP");

        flyway(MigrationVersion.LATEST).migrate();

        assertThat(jdbc.queryForObject("select city_id from restaurants", Integer.class)).isEqualTo(3550308);
    }

    @Test
    void restaurantWithUnknownCityMakesTheMigrationFail() {
        insertRestaurant("Cidade Inventada", "TO");

        assertThatThrownBy(() -> flyway(MigrationVersion.LATEST).migrate()).isInstanceOf(FlywayException.class);
        assertThat(jdbc.queryForObject("select city from restaurants", String.class)).isEqualTo("Cidade Inventada");
    }

    private Flyway flyway(MigrationVersion target) {
        return Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration", "classpath:db/local")
                .target(target)
                .load();
    }

    private void insertRestaurant(String city, String state) {
        jdbc.update("""
                insert into restaurants (name, address, neighborhood, city, state, lat, lng, cuisine_id)
                values ('Antigo', 'Rua 1', 'Centro', ?, ?, -10, -48, 7)
                """, city, state);
    }

}
