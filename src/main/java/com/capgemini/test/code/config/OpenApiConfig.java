package com.capgemini.test.code.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {
  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Capgemini Test - Gestión de usuarios")
                .description(
                    "API REST para crear y consultar usuarios de la sala 1, validar DNI"
                        + " y enviar notificaciones según el rol.")
                .version("1.0.0")
                .contact(new Contact().name("Repositorio del proyecto")));
  }
}
