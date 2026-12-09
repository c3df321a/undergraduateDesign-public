package qut.behindend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BehindEndApplication {

    public static void main(String[] args) {
        SpringApplication.run(BehindEndApplication.class, args);
    }

}
