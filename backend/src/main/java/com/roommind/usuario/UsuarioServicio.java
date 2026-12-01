package com.roommind.usuario;

import java.util.Objects;

import com.roommind.avatar.Avatar;
import com.roommind.avatar.AvatarRepositorio;
import com.roommind.avatar.HistorialAvatar;
import com.roommind.avatar.HistorialAvatarRepositorio;
import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.shared.JwtService;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reglas de cuenta y perfil (epica HE-01).
 *
 * <p>Al registrarse, el sistema crea la cuenta y genera el avatar inicial en el
 * mismo acto, como exige el criterio CA-01 de HE-01-HU01.</p>
 */
@Service
public class UsuarioServicio {

    /** Longitud minima de contrasena exigida por HE-01-HU01 CA-03. */
    private static final int LONGITUD_MINIMA_PASSWORD = 8;

    /** Vigencia del enlace de recuperacion, 30 minutos (HE-01-HU03). */
    private static final int MINUTOS_VIGENCIA_RECUPERACION = 30;

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepositorio usuarios;
    private final AvatarRepositorio avatares;
    private final HistorialAvatarRepositorio historial;
    private final PasswordEncoder codificador;
    private final JwtService jwt;

    public UsuarioServicio(UsuarioRepositorio usuarios, AvatarRepositorio avatares,
                           HistorialAvatarRepositorio historial, PasswordEncoder codificador,
                           JwtService jwt) {
        this.usuarios = usuarios;
        this.avatares = avatares;
        this.historial = historial;
        this.codificador = codificador;
        this.jwt = jwt;
    }

    /** Resultado de una autenticacion exitosa. */
    public record Sesion(String token, Long usuarioId, String nombre, String correo,
                         boolean avatarCreado) {
    }

    // ------------------------------------------------------------------
    // HE-01-HU01: registro
    // ------------------------------------------------------------------

    @Transactional
    public Sesion registrar(String nombre, String correo, String password) {
        String correoNormalizado = normalizarCorreo(correo);
        validarFormatoCorreo(correoNormalizado);
        validarPassword(password);

        if (usuarios.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw ApiException.conflicto("Ese correo ya esta en uso", "correo");
        }

        Usuario usuario = new Usuario(nombre.trim(), correoNormalizado,
                codificador.encode(password));
        usuarios.save(usuario);

        // El avatar inicial se genera junto con la cuenta; el jugador lo
        // personaliza despues en la pantalla de creacion de avatar.
        Avatar avatar = new Avatar(usuario.getId(), nombre.trim(), "EXPLORADOR",
                "medio", "castano", "miel", "neutro");
        avatares.save(avatar);
        historial.save(new HistorialAvatar(avatar.getId(), 1, 1,
                "Llegaste a la orilla del mar de las cenizas."));

        return new Sesion(jwt.emitir(usuario.getId(), usuario.getCorreo()), usuario.getId(),
                usuario.getNombre(), usuario.getCorreo(), false);
    }

    // ------------------------------------------------------------------
    // HE-01-HU02: inicio de sesion
    // ------------------------------------------------------------------

    public Sesion iniciarSesion(String correo, String password) {
        // El mensaje de error no revela cual de los dos datos es incorrecto
        // (HE-01-HU02 CA-02).
        Usuario usuario = usuarios.findByCorreoIgnoreCase(normalizarCorreo(correo))
                .orElseThrow(() -> ApiException.noAutorizado("Correo o contrasena incorrectos"));

        if (!codificador.matches(password, usuario.getPasswordHash())) {
            throw ApiException.noAutorizado("Correo o contrasena incorrectos");
        }

        return new Sesion(jwt.emitir(usuario.getId(), usuario.getCorreo()), usuario.getId(),
                usuario.getNombre(), usuario.getCorreo(), true);
    }

    // ------------------------------------------------------------------
    // HE-01-HU04: cierre de sesion
    // ------------------------------------------------------------------

    public void cerrarSesion(String token) {
        jwt.invalidar(token);
    }

    // ------------------------------------------------------------------
    // HE-01-HU03: recuperacion de contrasena
    // ------------------------------------------------------------------

    /**
     * Genera un token de recuperacion con vigencia limitada.
     *
     * <p>En un despliegue real el token viaja por correo; aqui se devuelve para
     * que el prototipo pueda completar el flujo sin servidor de correo. El
     * token se guarda con hash, nunca en claro.</p>
     */
    @Transactional
    public String solicitarRecuperacion(String correo) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(normalizarCorreo(correo)).orElse(null);
        if (usuario == null) {
            // No se revela si el correo existe, para no filtrar cuentas.
            return null;
        }
        byte[] bytes = new byte[24];
        ALEATORIO.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        usuario.setTokenRecuperacionHash(codificador.encode(token));
        usuario.setTokenRecuperacionExpira(
                Instant.now().plusSeconds(MINUTOS_VIGENCIA_RECUPERACION * 60L));
        usuarios.save(usuario);
        return token;
    }

    @Transactional
    public void restablecerPassword(String correo, String token, String passwordNueva) {
        validarPassword(passwordNueva);
        Usuario usuario = usuarios.findByCorreoIgnoreCase(normalizarCorreo(correo))
                .orElseThrow(() -> ApiException.invalido(
                        "El enlace de recuperacion no es valido", "token"));

        if (usuario.getTokenRecuperacionHash() == null
                || usuario.getTokenRecuperacionExpira() == null
                || usuario.getTokenRecuperacionExpira().isBefore(Instant.now())) {
            throw ApiException.invalido(
                    "El enlace expiro. Solicita uno nuevo para continuar.", "token");
        }
        if (!codificador.matches(token, usuario.getTokenRecuperacionHash())) {
            throw ApiException.invalido("El enlace de recuperacion no es valido", "token");
        }

        usuario.setPasswordHash(codificador.encode(passwordNueva));
        usuario.setTokenRecuperacionHash(null);
        usuario.setTokenRecuperacionExpira(null);
        usuarios.save(usuario);
    }

    // ------------------------------------------------------------------
    // HE-01-HU05: edicion de perfil
    // ------------------------------------------------------------------

    @Transactional
    public Usuario actualizarPerfil(Long usuarioId, String nombre, String correo, String foto) {
        Usuario usuario = obtener(usuarioId);

        if (correo != null && !correo.isBlank()) {
            String nuevo = normalizarCorreo(correo);
            validarFormatoCorreo(nuevo);
            if (!nuevo.equalsIgnoreCase(usuario.getCorreo())
                    && usuarios.existsByCorreoIgnoreCase(nuevo)) {
                throw ApiException.conflicto(
                        "Ese correo ya esta registrado por otra cuenta", "correo");
            }
            usuario.setCorreo(nuevo);
        }
        if (nombre != null && !nombre.isBlank()) {
            usuario.setNombre(nombre.trim());
        }
        if (foto != null) {
            usuario.setFoto(foto);
        }
        return usuarios.save(Objects.requireNonNull(usuario));
    }

    // ------------------------------------------------------------------
    // HE-07: preferencias
    // ------------------------------------------------------------------

    @Transactional
    public Usuario actualizarPreferencias(Long usuarioId, Enums.Tema tema, Boolean sonido,
                                          Boolean misiones, Boolean logrosActivos,
                                          Boolean recordatorios, Integer antelacionHoras) {
        Usuario usuario = obtener(usuarioId);
        if (tema != null) {
            usuario.setTema(tema);
        }
        if (sonido != null) {
            usuario.setSonidoActivo(sonido);
        }
        if (misiones != null) {
            usuario.setNotificarMisiones(misiones);
        }
        if (logrosActivos != null) {
            usuario.setNotificarLogros(logrosActivos);
        }
        if (recordatorios != null) {
            usuario.setNotificarRecordatorios(recordatorios);
        }
        if (antelacionHoras != null) {
            if (antelacionHoras < 1 || antelacionHoras > 336) {
                throw ApiException.invalido(
                        "La antelacion debe estar entre 1 y 336 horas", "antelacionHoras");
            }
            usuario.setAntelacionRecordatorioHoras(antelacionHoras);
        }
        return usuarios.save(Objects.requireNonNull(usuario));
    }

    public Usuario obtener(Long usuarioId) {
        return usuarios.findById(Objects.requireNonNull(usuarioId))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario"));
    }

    // ------------------------------------------------------------------
    // Validaciones
    // ------------------------------------------------------------------

    private static String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase();
    }

    private static void validarFormatoCorreo(String correo) {
        if (!correo.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw ApiException.invalido("El formato del correo no es valido", "correo");
        }
    }

    private static void validarPassword(String password) {
        if (password == null || password.length() < LONGITUD_MINIMA_PASSWORD) {
            throw ApiException.invalido(
                    "La contrasena debe tener al menos " + LONGITUD_MINIMA_PASSWORD
                            + " caracteres", "password");
        }
    }
}
