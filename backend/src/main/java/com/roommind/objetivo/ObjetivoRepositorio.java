package com.roommind.objetivo;

import com.roommind.shared.Enums;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Acceso a los objetivos del jugador. */
public interface ObjetivoRepositorio extends JpaRepository<Objetivo, Long> {

    List<Objetivo> findByUsuarioIdAndEliminadoFalseOrderByFechaLimiteAsc(Long usuarioId);

    List<Objetivo> findByUsuarioIdAndEstadoAndEliminadoFalse(Long usuarioId,
                                                             Enums.EstadoObjetivo estado);

    List<Objetivo> findByUsuarioIdAndCategoriaCodigoAndEliminadoFalse(Long usuarioId,
                                                                      String categoriaCodigo);

    Optional<Objetivo> findByIdAndUsuarioIdAndEliminadoFalse(Long id, Long usuarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Objetivo o where o.id = :id and o.usuarioId = :usuarioId and o.eliminado = false")
    Optional<Objetivo> buscarParaActualizar(@Param("id") Long id, @Param("usuarioId") Long usuarioId);

    long countByUsuarioIdAndEliminadoFalse(Long usuarioId);

    long countByUsuarioIdAndEstadoAndEliminadoFalse(Long usuarioId, Enums.EstadoObjetivo estado);

    /** Objetivos en preparacion cuyo plazo ya vencio: deben abrir su mazmorra. */
    List<Objetivo> findByEstadoAndFechaLimiteLessThanAndEliminadoFalse(
            Enums.EstadoObjetivo estado, LocalDate fecha);

    List<Objetivo> findByEstadoAndEliminadoFalse(Enums.EstadoObjetivo estado);
}
