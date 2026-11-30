package com.roommind.config;

import com.roommind.shared.JwtService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Filtro que resuelve la identidad del usuario a partir del encabezado
 * {@code Authorization: Bearer <token>} y la publica como atributo
 * {@code usuarioId} de la peticion.
 *
 * <p>Las rutas publicas (registro, login, recuperacion de contrasena y
 * catalogos de solo lectura) pasan sin token. El resto exige un token valido.</p>
 */
@Component
@Order(1)
public class FiltroAutenticacion implements Filter {

    /** Prefijos accesibles sin autenticacion. */
    private static final List<String> RUTAS_PUBLICAS = List.of(
            "/api/usuarios/registro",
            "/api/usuarios/login",
            "/api/usuarios/recuperar-password",
            "/api/usuarios/restablecer-password",
            "/api/catalogos",
            "/api/salud"
    );

    public static final String ATRIBUTO_USUARIO = "usuarioId";
    public static final String ATRIBUTO_TOKEN = "tokenActual";

    private final JwtService jwtService;

    public FiltroAutenticacion(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest peticion = (HttpServletRequest) request;
        HttpServletResponse respuesta = (HttpServletResponse) response;
        String ruta = peticion.getRequestURI();

        // Las peticiones de sondeo CORS nunca llevan token.
        if ("OPTIONS".equalsIgnoreCase(peticion.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String token = extraerToken(peticion);
        Long usuarioId = jwtService.verificar(token);
        if (usuarioId != null) {
            peticion.setAttribute(ATRIBUTO_USUARIO, usuarioId);
            peticion.setAttribute(ATRIBUTO_TOKEN, token);
        }

        if (usuarioId == null && !esPublica(ruta)) {
            respuesta.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            respuesta.setContentType("application/json;charset=UTF-8");
            respuesta.getWriter().write(
                    "{\"estado\":401,\"mensaje\":\"Sesion no valida o expirada\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean esPublica(String ruta) {
        if (!ruta.startsWith("/api/")) {
            return true;
        }
        return RUTAS_PUBLICAS.stream().anyMatch(ruta::startsWith);
    }

    private String extraerToken(HttpServletRequest peticion) {
        String cabecera = peticion.getHeader("Authorization");
        if (cabecera != null && cabecera.startsWith("Bearer ")) {
            return cabecera.substring(7).trim();
        }
        return null;
    }
}
