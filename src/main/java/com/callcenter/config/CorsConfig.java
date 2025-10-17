package com.callcenter.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns(
                    "http://localhost:*",
                    "http://192.168.*.*:*",
                    "https://*.netlify.app",
                    "https://unfailed-controvertibly-lovie.ngrok-free.dev",
                    "https://discador.netlify.app",
                    "https://*.ngrok-free.app",
                    "http://cobranza.contactototal.com.pe",
                    "https://cobranza.contactototal.com.pe"
                )
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
