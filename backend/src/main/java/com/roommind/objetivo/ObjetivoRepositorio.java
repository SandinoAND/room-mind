package com.roommind.objetivo;

import com.roommind.shared.Enums;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los objetivos del jugador. */
public interface ObjetivoRepositorio extends JpaRepository<Objetivo, Long> {

    List<Objetivo> findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(Long usuarioId);

    List<Objetivo> findByUsuarioIdAndEstadoAndEliminadoFalse(Long usuarioId,
                                                             Enums.EstadoObjetivo estado);

    List<Objetivo> findByUsuarioIdAndCategoriaCodigoAndEliminadoFalse(Long usuarioId,
                                                                      String categoriaCodigo);

    Optional<Objetivo> findByIdAndUsuarioIdAndEliminadoFalse(Long id, Long usuarioId);

    long countByUsuarioIdAndEliminadoFalse(Long usuarioId);

    long countByUsuarioIdAndEstadoAndEliminadoFalse(Long usuarioId, Enums.EstadoObjetivo estado);

    /** Objetivos en preparacion cuyo plazo ya vencio: deben abrir su mazmorra. */
    List<Objetivo> findByEstadoAndFechaLimiteLessThanEqualAndEliminadoFalse(
            Enums.EstadoObjetivo estado, LocalDate fecha);

    List<Objetivo> findByEstadoAndEliminadoFalse(Enums.EstadoObjetivo estado);
}
