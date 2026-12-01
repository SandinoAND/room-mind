package com.roommind.config;

import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

/**
 * Configuracion transversal: CORS para el frontend React y el codificador de
 * contrasenas (bcrypt, nunca texto plano - HE-01-HU01).
 *
 * <p>CORS va en un filtro de maxima prioridad para que tambien las respuestas
 * del filtro de autenticacion (por ejemplo un 401) lleven sus cabeceras.</p>
 */
@Configuration
public class ConfiguracionWeb {

    private static final Logger LOG = LoggerFactory.getLogger(ConfiguracionWeb.class);

    private static final String ORIGENES_PREDETERMINADOS =
            "https://room-mind.vercel.app,http://localhost:5173,http://127.0.0.1:5173";

    private final List<String> origenes;

    public ConfiguracionWeb(
            @Value("${roommind.cors.origenes:" + ORIGENES_PREDETERMINADOS + "}")
            String origenesConfigurados) {
        this.origenes = Arrays.stream(origenesConfigurados.split(","))
                .map(String::trim)
                .filter(origen -> !origen.isEmpty())
                .filter(ConfiguracionWeb::esOrigenAcotado)
                .toList();
        if (origenes.isEmpty()) {
            LOG.warn("No quedo ningun origen CORS permitido: ningun navegador podra usar la API.");
        }
    }

    /**
     * Un comodin solo se acepta si el host tiene un prefijo fijo, como
     * {@code https://room-mind-*.vercel.app} (las vistas previas de Vercel).
     * Un {@code *} suelto o un host que empieza por {@code *} abririan la API a
     * cualquier sitio, asi que se descartan.
     */
    private static boolean esOrigenAcotado(String origen) {
        if (!origen.contains("*")) {
            return true;
        }
        int separador = origen.indexOf("://");
        String host = separador >= 0 ? origen.substring(separador + 3) : origen;
        boolean acotado = !host.startsWith("*");
        if (!acotado) {
            LOG.warn("Origen CORS descartado por demasiado abierto: {}", origen);
        }
        return acotado;
    }

    @Bean
    public FilterRegistrationBean<CorsFilter> filtroCors() {
        CorsConfiguration cors = new CorsConfiguration();
        // Patrones en lugar de origenes exactos para admitir los comodines acotados.
        cors.setAllowedOriginPatterns(origenes);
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
