package shukangbao.ai.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.io.File;

@SpringBootApplication
@ComponentScan(basePackages = "shukangbao.ai")
@EnableJpaRepositories(basePackages = "shukangbao.ai.database")
@EntityScan(basePackages = "shukangbao.ai.database")
public class AuthApplication {
    public static void main(String[] args) {
        System.out.println("SQLite DB absolute path: " + new File("shukangbao.db").getAbsolutePath());
        SpringApplication.run(AuthApplication.class, args);
    }
}
