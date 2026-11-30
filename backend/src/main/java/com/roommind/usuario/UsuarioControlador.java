package com.roommind.usuario;

import com.roommind.config.FiltroAutenticacion;
import com.roommind.shared.Enums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de cuenta, perfil y preferencias (epicas HE-01 y HE-07). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioControlador {

    private final UsuarioServicio servicio;

    public UsuarioControlador(UsuarioServicio servicio) {
        this.servicio = servicio;
    }

    // --- Cuerpos de peticion ---

    public record PeticionRegistro(
            @NotBlank(message = "El nombre es obligatorio") String nombre,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El formato del correo no es valido") String correo,
            @NotBlank(message = "La contrasena es obligatoria")
            @Size(min = 8, message = "La contrasena debe tener al menos 8 caracteres")
            String password) {
    }

    public record PeticionLogin(
            @NotBlank(message = "El correo es obligatorio") String correo,
            @NotBlank(message = "La contrasena es obligatoria") String password) {
    }

    public record PeticionRecuperacion(
            @NotBlank(message = "El correo es obligatorio") String correo) {
    }

    public record PeticionRestablecer(
            @NotBlank String correo,
            @NotBlank String token,
            @NotBlank @Size(min = 8, message = "La contrasena debe tener al menos 8 caracteres")
            String password) {
    }

    public record PeticionPerfil(String nombre, String correo, String foto) {
    }

    public record PeticionPreferencias(Enums.Tema tema, Boolean sonidoActivo,
                                       Boolean notificarMisiones, Boolean notificarLogros,
                                       Boolean notificarRecordatorios,
                                       Integer antelacionRecordatorioHoras) {
    }

    // --- HE-01-HU01 ---

    @PostMapping("/registro")
    public ResponseEntity<UsuarioServicio.Sesion> registro(
            @Valid @RequestBody PeticionRegistro peticion) {
        var sesion = servicio.registrar(peticion.nombre(), peticion.correo(), peticion.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(sesion);
    }

    // --- HE-01-HU02 ---

    @PostMapping("/login")
    public UsuarioServicio.Sesion login(@Valid @RequestBody PeticionLogin peticion) {
        return servicio.iniciarSesion(peticion.correo(), peticion.password());
    }

    // --- HE-01-HU04 ---

    @PostMapping("/logout")
    public Map<String, Object> logout(
            @RequestAttribute(name = FiltroAutenticacion.ATRIBUTO_TOKEN, required = false)
            String token) {
        servicio.cerrarSesion(token);
        return Map.of("mensaje", "Sesion cerrada. El token quedo invalidado.");
    }

    // --- HE-01-HU03 ---

    @PostMapping("/recuperar-password")
    public Map<String, Object> recuperar(@Valid @RequestBody PeticionRecuperacion peticion) {
        String token = servicio.solicitarRecuperacion(peticion.correo());
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("mensaje", "Si el correo esta registrado, recibiras un enlace de "
                + "recuperacion valido por 30 minutos.");
        // Solo para el prototipo: permite completar el flujo sin servidor de correo.
        if (token != null) {
            salida.put("tokenDemostracion", token);
        }
        return salida;
    }

    @PostMapping("/restablecer-password")
    public Map<String, Object> restablecer(@Valid @RequestBody PeticionRestablecer peticion) {
        servicio.restablecerPassword(peticion.correo(), peticion.token(), peticion.password());
        return Map.of("mensaje", "Tu contrasena fue actualizada. Ya puedes iniciar sesion.");
    }

    // --- Perfil y preferencias ---

    @GetMapping("/me")
    public Map<String, Object> perfil(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId) {
        return aMapa(servicio.obtener(usuarioId));
    }

    @PutMapping("/{id}/perfil")
    public Map<String, Object> actualizarPerfil(
            @PathVariable Long id,
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestBody PeticionPerfil peticion) {
        // Un usuario solo puede editar su propio perfil.
        if (id != null && !id.equals(usuarioId)) {
            throw com.roommind.shared.ApiException.prohibido(
                    "No puedes editar el perfil de otra cuenta");
        }
        return aMapa(servicio.actualizarPerfil(usuarioId, peticion.nombre(),
                peticion.correo(), peticion.foto()));
    }

    @PutMapping("/me/preferencias")
    public Map<String, Object> actualizarPreferencias(
            @RequestAttribute(FiltroAutenticacion.ATRIBUTO_USUARIO) Long usuarioId,
            @RequestBody PeticionPreferencias peticion) {
        return aMapa(servicio.actualizarPreferencias(usuarioId, peticion.tema(),
                peticion.sonidoActivo(), peticion.notificarMisiones(),
                peticion.notificarLogros(), peticion.notificarRecordatorios(),
                peticion.antelacionRecordatorioHoras()));
    }

    private Map<String, Object> aMapa(Usuario usuario) {
        Map<String, Object> salida = new LinkedHashMap<>();
        salida.put("id", usuario.getId());
        salida.put("nombre", usuario.getNombre());
        salida.put("correo", usuario.getCorreo());
        salida.put("foto", usuario.getFoto());
        salida.put("fechaRegistro", usuario.getFechaRegistro());
        salida.put("tema", usuario.getTema());
        salida.put("sonidoActivo", usuario.isSonidoActivo());
        salida.put("notificarMisiones", usuario.isNotificarMisiones());
        salida.put("notificarLogros", usuario.isNotificarLogros());
        salida.put("notificarRecordatorios", usuario.isNotificarRecordatorios());
        salida.put("antelacionRecordatorioHoras", usuario.getAntelacionRecordatorioHoras());
        salida.put("penalizado", usuario.isPenalizado());
        salida.put("tareasParaRedencion", usuario.getTareasParaRedencion());
        return salida;
    }
}
