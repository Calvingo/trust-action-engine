package com.trustactionengine;

import java.util.Arrays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TrustActionEngineApplication {

    public static void main(String[] args) {
        applicationFor(args).run(args);
    }

    static SpringApplication applicationFor(String[] args) {
        SpringApplication application = new SpringApplication(TrustActionEngineApplication.class);
        if (Arrays.asList(args).contains("--demo")) {
            application.setWebApplicationType(WebApplicationType.NONE);
        }
        return application;
    }
}
