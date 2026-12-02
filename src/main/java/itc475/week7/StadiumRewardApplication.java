package itc475.week7;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StadiumRewardApplication {

    public static void main(String[] args) {
        SpringApplication.run(StadiumRewardApplication.class, args);
    }
}
