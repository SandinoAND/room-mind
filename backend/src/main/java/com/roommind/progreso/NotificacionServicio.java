package com.roommind.progreso;

import com.roommind.shared.ApiException;
import com.roommind.shared.Enums;
import com.roommind.usuario.Usuario;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creacion y consulta de notificaciones (HE-06-HU05 y HE-07-HU01).
 *
 * <p>Respeta las preferencias del usuario: una notificacion de un tipo
 * desactivado simplemente no se crea, y el cambio aplica de inmediato sin
 * reiniciar la aplicacion.</p>
 */
@Service
public class NotificacionServicio {

    private final NotificacionRepositorio notificaciones;

    public NotificacionServicio(NotificacionRepositorio notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional
    public void crear(Usuario usuario, Enums.TipoNotificacion tipo, String titulo,
                      String mensaje, String icono) {
        if (!estaActivado(usuario, tipo)) {
            return;
        }
        notificaciones.save(new Notificacion(usuario.getId(), tipo, titulo,
                recortar(mensaje), icono));
    }

    public List<Notificacion> listar(Long usuarioId) {
        return notificaciones.findByUsuarioIdOrderByFechaDesc(usuarioId);
    }

    public long sinLeer(Long usuarioId) {
        return notificaciones.countByUsuarioIdAndLeidaFalse(usuarioId);
    }

    @Transactional
    public void marcarLeida(Long usuarioId, Long notificacionId) {
        Notificacion notificacion = notificaciones
                .findByIdAndUsuarioId(notificacionId, usuarioId)
                .orElseThrow(() -> ApiException.noEncontrado("La notificacion"));
        notificacion.setLeida(true);
        notificaciones.save(notificacion);
    }

    @Transactional
    public int marcarTodasLeidas(Long usuarioId) {
        List<Notificacion> pendientes = notificaciones.findByUsuarioIdAndLeidaFalse(usuarioId);
        pendientes.forEach(n -> n.setLeida(true));
        notificaciones.saveAll(pendientes);
        return pendientes.size();
    }

    private boolean estaActivado(Usuario usuario, Enums.TipoNotificacion tipo) {
        return switch (tipo) {
            case MISION -> usuario.isNotificarMisiones();
            case LOGRO -> usuario.isNotificarLogros();
            case RECORDATORIO -> usuario.isNotificarRecordatorios();
            // Las sospechas y los eventos siempre se avisan: el usuario necesita
            // poder revisar su registro antes de cualquier castigo (HE-10-HU04).
            case SOSPECHA, EVENTO -> true;
        };
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.length() > 490 ? texto.substring(0, 490) + "..." : texto;
    }
}
