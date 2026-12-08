package com.sapient.hffeurekaserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class HffEurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(HffEurekaServerApplication.class, args);
    }
}
