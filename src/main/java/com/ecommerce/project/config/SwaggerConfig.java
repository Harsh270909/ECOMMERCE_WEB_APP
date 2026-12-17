package com.ecommerce.project.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {


    @Bean
    public OpenAPI customOpenAPI()
    {

        // this scheme is being used for bearer token that will be used in swagger ui
        // so which means that ther will be a authorize button that will be enabled int he
        // swagger ui
        // this line of code tells the swagger ui that we want to use tokens
        // passed in HTTP authorization header

        SecurityScheme beareScheme=new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("JWT Bearer Token");

        // IN this we tell the above security scheme is required for all the api calls

        SecurityRequirement bearerRequirement=new SecurityRequirement()
                .addList("Bearer Authentication");


        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",beareScheme))
                .addSecurityItem(bearerRequirement);

    }
}
