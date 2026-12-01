package com.padaria.plataforma_padaria_back;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PlataformaPadariaBackApplication {
    public static void main(String[] args) {
        SpringApplication.run(PlataformaPadariaBackApplication.class, args);
    }
}
