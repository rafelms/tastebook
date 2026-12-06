package br.com.tastebook.architecture;

import br.com.tastebook.TastebookApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTest {

    @Test
    void modulesRespectTheirBoundaries() {
        ApplicationModules.of(TastebookApplication.class).verify();
    }

}
