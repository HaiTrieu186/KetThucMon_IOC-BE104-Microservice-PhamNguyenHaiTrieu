package ptithcm.eurekeservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EurekeServiceApplication.class, args);
    }

}
