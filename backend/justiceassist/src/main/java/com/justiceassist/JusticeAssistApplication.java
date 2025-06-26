package com.justiceassist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class JusticeAssistApplication {

    public static void main(String[] args) {
        SpringApplication.run(JusticeAssistApplication.class, args);
    }
}
