package com.roommind.honestidad;

import com.roommind.shared.Enums;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las marcas de sospecha. */
public interface SospechaRepositorio extends JpaRepository<Sospecha, Long> {

    List<Sospecha> findByUsuarioIdOrderByFechaDeteccionDesc(Long usuarioId);

    List<Sospecha> findByUsuarioIdAndEstadoIn(Long usuarioId, List<Enums.EstadoSospecha> estados);

    Optional<Sospecha> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** Sospechas cuyo plazo de respuesta vencio sin que el usuario contestara. */
    List<Sospecha> findByEstadoInAndFechaLimiteRespuestaLessThan(
            List<Enums.EstadoSospecha> estados, Instant fecha);
}
