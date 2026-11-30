package com.roommind.evento;

import com.roommind.shared.Enums;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al historial de eventos especiales del jugador. */
public interface EventoUsuarioRepositorio extends JpaRepository<EventoUsuario, Long> {

    List<EventoUsuario> findByUsuarioIdOrderByFechaAparicionDesc(Long usuarioId);

    List<EventoUsuario> findByUsuarioIdAndEstado(Long usuarioId, Enums.EstadoEvento estado);

    Optional<EventoUsuario> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<EventoUsuario> findByUsuarioIdAndEventoCodigoAndFechaAparicionAfter(
            Long usuarioId, String eventoCodigo, Instant desde);

    long countByUsuarioIdAndFechaAparicionAfter(Long usuarioId, Instant desde);
}
