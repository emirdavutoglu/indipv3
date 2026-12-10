package com.sepetimce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SepetimceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SepetimceApplication.class, args);
    }
}
