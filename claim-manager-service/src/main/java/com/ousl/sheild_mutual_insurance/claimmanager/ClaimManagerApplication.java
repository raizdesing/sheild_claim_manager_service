package com.ousl.sheild_mutual_insurance.claimmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ClaimManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClaimManagerApplication.class, args);
    }
}
