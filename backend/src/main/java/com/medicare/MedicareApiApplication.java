package com.medicare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MedicareApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedicareApiApplication.class, args);
    }
}
