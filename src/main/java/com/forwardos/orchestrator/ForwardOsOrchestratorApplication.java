package com.forwardos.orchestrator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ForwardOsOrchestratorApplication {
    public static void main(String[] args) {
        SpringApplication.run(ForwardOsOrchestratorApplication.class, args);
    }
}
