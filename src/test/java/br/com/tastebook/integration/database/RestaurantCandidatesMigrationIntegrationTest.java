package br.com.tastebook.integration.database;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

class RestaurantCandidatesMigrationIntegrationTest {

    private final PostgreSQLContainer postgres =
            new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));

    private JdbcTemplate jdbc;

    @BeforeEach
    void migrateUntilPreviousVersionWithSupabaseRoles() {
        postgres.start();
        jdbc = new JdbcTemplate(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
        flyway(MigrationVersion.fromVersion("10")).migrate();
        jdbc.execute("create role anon nologin");
        jdbc.execute("create role authenticated nologin");
        jdbc.execute("alter default privileges in schema public grant all on tables to anon, authenticated");
    }

    @AfterEach
    void stopDatabase() {
        postgres.stop();
    }

    @Test
    void candidatesTableGetsNoGrantsForSupabaseRoles() {
        flyway(MigrationVersion.LATEST).migrate();

        assertThat(jdbc.queryForObject(
                "select has_table_privilege('anon', 'public.restaurant_candidates', 'select')", Boolean.class))
                .isFalse();
        assertThat(jdbc.queryForObject(
                "select has_table_privilege('authenticated', 'public.restaurant_candidates', 'insert')", Boolean.class))
                .isFalse();
    }

    private Flyway flyway(MigrationVersion target) {
        return Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration", "classpath:db/local")
                .target(target)
                .load();
    }

}
