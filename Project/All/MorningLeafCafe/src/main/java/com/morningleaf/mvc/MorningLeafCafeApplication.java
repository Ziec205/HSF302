package com.morningleaf.mvc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MorningLeafCafeApplication {

    public static void main(String[] args) {
        SpringApplication.run(MorningLeafCafeApplication.class, args);
    }
}
