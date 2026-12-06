package br.com.tastebook.integration;

import br.com.tastebook.support.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApplicationContextIntegrationTest {

    @Test
    void contextLoads() {
    }

}
