package com.roommind.shared;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Emision y verificacion de tokens JWT firmados con HMAC-SHA256.
 *
 * <p>Se implementa sobre la criptografia del JDK para no depender de librerias
 * externas: el token es el estandar de tres partes
 * {@code base64url(header).base64url(payload).base64url(firma)}.</p>
 *
 * <p>Historias cubiertas: HE-01-HU02 (inicio de sesion con token) y
 * HE-01-HU04 (cierre de sesion mediante lista negra).</p>
 */
@Service
public class JwtService {

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secreto;
    private final long duracionSegundos;

    /** Tokens invalidados por un cierre de sesion explicito. */
    private final Map<String, Instant> listaNegra = new HashMap<>();

    public JwtService(
            @Value("${roommind.jwt.secreto}") String secreto,
            @Value("${roommind.jwt.duracion-segundos:86400}") long duracionSegundos) {
        this.secreto = secreto.getBytes(StandardCharsets.UTF_8);
        this.duracionSegundos = duracionSegundos;
    }

    /** Genera un token para el usuario indicado. */
    public String emitir(Long usuarioId, String correo) {
        long ahora = Instant.now().getEpochSecond();
        long expira = ahora + duracionSegundos;
        String payload = "{\"sub\":\"" + usuarioId + "\",\"correo\":\"" + escapar(correo)
                + "\",\"iat\":" + ahora + ",\"exp\":" + expira + "}";

        String cuerpo = codificar(HEADER_JSON) + "." + codificar(payload);
        return cuerpo + "." + ENCODER.encodeToString(firmar(cuerpo));
    }

    /**
     * Verifica firma, expiracion y lista negra.
     *
     * @return el id del usuario, o {@code null} si el token no es valido.
     */
    public Long verificar(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            return null;
        }
        String cuerpo = partes[0] + "." + partes[1];
        byte[] firmaEsperada = firmar(cuerpo);
        byte[] firmaRecibida;
        try {
            firmaRecibida = DECODER.decode(partes[2]);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!java.security.MessageDigest.isEqual(firmaEsperada, firmaRecibida)) {
            return null;
        }
        if (estaInvalidado(token)) {
            return null;
        }

        String payload = new String(DECODER.decode(partes[1]), StandardCharsets.UTF_8);
        Long expiracion = leerNumero(payload, "exp");
        if (expiracion == null || expiracion < Instant.now().getEpochSecond()) {
            return null;
        }
        return leerNumero(payload, "sub");
    }

    /** Invalida un token concreto (cierre de sesion seguro, HE-01-HU04). */
    public void invalidar(String token) {
        if (token != null && !token.isBlank()) {
            limpiarVencidos();
            listaNegra.put(token, Instant.now().plusSeconds(duracionSegundos));
        }
    }

    private boolean estaInvalidado(String token) {
        limpiarVencidos();
        return listaNegra.containsKey(token);
    }

    private void limpiarVencidos() {
        Instant ahora = Instant.now();
        listaNegra.entrySet().removeIf(entrada -> entrada.getValue().isBefore(ahora));
    }

    private byte[] firmar(String cuerpo) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto, "HmacSHA256"));
            return mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible firmar el token", e);
        }
    }

    private static String codificar(String texto) {
        return ENCODER.encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }

    private static String escapar(String texto) {
        return texto == null ? "" : texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Lectura minima de un campo numerico del payload, sin dependencias de JSON. */
    private static Long leerNumero(String json, String campo) {
        String marca = "\"" + campo + "\":";
        int inicio = json.indexOf(marca);
        if (inicio < 0) {
            return null;
        }
        inicio += marca.length();
        if (inicio < json.length() && json.charAt(inicio) == '"') {
            inicio++;
        }
        int fin = inicio;
        while (fin < json.length() && Character.isDigit(json.charAt(fin))) {
            fin++;
        }
        if (fin == inicio) {
            return null;
        }
        try {
            return Long.parseLong(json.substring(inicio, fin));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
