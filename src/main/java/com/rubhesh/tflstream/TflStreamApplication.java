package com.rubhesh.tflstream;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TflStreamApplication {

    public static void main(String[] args) {
        SpringApplication.run(TflStreamApplication.class, args);
    }
}
