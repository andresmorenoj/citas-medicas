package com.sursalud.citas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

/**
 * Información general que se muestra en Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI().info(new Info()
                .title("API Gestión de Citas Médicas - Clínica Sur Salud – Soacha, Cundinamarca")
                .description("API REST para registrar pacientes y medicos, y solicitar, consultar y cancelar citas medicas.")
                .version("1.0.0")
                .contact(new Contact().name("Andres Felipe Moreno Jimenez")));
    }
}
