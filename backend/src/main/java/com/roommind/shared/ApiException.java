package com.roommind.shared;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con un estado HTTP asociado.
 * Lo traduce a respuesta JSON el {@link ManejadorErrores}.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus estado;
    private final String campo;

    public ApiException(HttpStatus estado, String mensaje) {
        this(estado, mensaje, null);
    }

    public ApiException(HttpStatus estado, String mensaje, String campo) {
        super(mensaje);
        this.estado = estado;
        this.campo = campo;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public String getCampo() {
        return campo;
    }

    public static ApiException noEncontrado(String recurso) {
        return new ApiException(HttpStatus.NOT_FOUND, recurso + " no existe");
    }

    public static ApiException conflicto(String mensaje, String campo) {
        return new ApiException(HttpStatus.CONFLICT, mensaje, campo);
    }

    public static ApiException invalido(String mensaje, String campo) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje, campo);
    }

    public static ApiException noAutorizado(String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, mensaje);
    }

    public static ApiException prohibido(String mensaje) {
        return new ApiException(HttpStatus.FORBIDDEN, mensaje);
    }
}
