package com.roommind.shared;

import java.util.Objects;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduce las excepciones del dominio a respuestas JSON uniformes. */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> apiException(ApiException ex) {
        return ResponseEntity.status(Objects.requireNonNull(ex.getEstado()))
                .body(cuerpo(ex.getEstado(), ex.getMessage(), ex.getCampo()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex) {
        var error = ex.getBindingResult().getFieldErrors().stream().findFirst();
        String campo = error.map(e -> e.getField()).orElse(null);
        String mensaje = error.map(e -> e.getDefaultMessage()).orElse("Datos invalidos");
        return ResponseEntity.badRequest().body(cuerpo(HttpStatus.BAD_REQUEST, mensaje, campo));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> general(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(cuerpo(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error inesperado: " + ex.getMessage(), null));
    }

    private Map<String, Object> cuerpo(HttpStatus estado, String mensaje, String campo) {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("instante", Instant.now().toString());
        salida.put("estado", estado.value());
        salida.put("mensaje", mensaje);
        if (campo != null) {
            salida.put("campo", campo);
        }
        return salida;
    }
}
