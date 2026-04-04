package shukangbao.ai.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

import java.io.File;

@SpringBootApplication
@ComponentScan(basePackages = "shukangbao.ai")
@EnableJpaRepositories(basePackages = "shukangbao.ai.database")
@EntityScan(basePackages = "shukangbao.ai.database")
@EnableAsync
public class AuthApplication {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthApplication.class);

    public static void main(String[] args) {
        LOGGER.info("Working directory: {}", new File(".").getAbsolutePath());
        SpringApplication.run(AuthApplication.class, args);
    }
}
