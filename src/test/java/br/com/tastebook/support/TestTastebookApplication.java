package br.com.tastebook.support;

import br.com.tastebook.TastebookApplication;
import org.springframework.boot.SpringApplication;

public class TestTastebookApplication {

    public static void main(String[] args) {
        SpringApplication.from(TastebookApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
