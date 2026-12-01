package com.roommind.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class ConfiguracionWeb {

    private static final String ORIGENES_PREDETERMINADOS =
            "https://room-mind.vercel.app,http://localhost:5173,http://127.0.0.1:5173";

    private final List<String> origenes;

    public ConfiguracionWeb(
            @Value("${roommind.cors.origenes:" + ORIGENES_PREDETERMINADOS + "}")
            String origenesConfigurados) {
        this.origenes = Arrays.stream(origenesConfigurados.split(","))
                .map(String::trim)
                .filter(origen -> !origen.isEmpty() && !origen.contains("*"))
                .toList();
    }

    @Bean
    public FilterRegistrationBean<CorsFilter> filtroCors() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origenes);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource origen = new UrlBasedCorsConfigurationSource();
        origen.registerCorsConfiguration("/api/**", cors);

        FilterRegistrationBean<CorsFilter> registro =
                new FilterRegistrationBean<>(new CorsFilter(origen));
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}