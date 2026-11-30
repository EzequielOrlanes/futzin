package com.futzin.bootstrap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.futzin")
public class FutzinApplication {

    public static void main(String[] args) {
        SpringApplication.run(FutzinApplication.class, args);
    }
}
