package com.projects.chamados;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ChamadosApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChamadosApplication.class, args);

        System.out.println("*** Swagger UI: http://localhost:8080/swagger-ui/index.html");
    }
}
