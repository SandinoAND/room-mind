package com.roommind.objetivo;

import com.roommind.shared.Enums;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las tareas de la fase de preparacion. */
public interface TareaRepositorio extends JpaRepository<Tarea, Long> {

    List<Tarea> findByObjetivoIdOrderBySecuenciaAsc(Long objetivoId);

    List<Tarea> findByObjetivoIdAndEstado(Long objetivoId, Enums.EstadoTarea estado);

    Optional<Tarea> findFirstByObjetivoIdOrderBySecuenciaDesc(Long objetivoId);

    long countByObjetivoId(Long objetivoId);

    long countByObjetivoIdAndEstado(Long objetivoId, Enums.EstadoTarea estado);

    Optional<Tarea> findByIdAndObjetivoId(Long id, Long objetivoId);

    /** Tareas pendientes cuyo periodo vencio: el cierre diario las marca incumplidas. */
    List<Tarea> findByEstadoAndPeriodoFinLessThan(Enums.EstadoTarea estado, LocalDate fecha);

    /** Cumplimientos recientes de un objetivo, para la deteccion de patrones (HE-10-HU03). */
    List<Tarea> findByObjetivoIdAndFechaCumplimientoAfter(Long objetivoId, Instant desde);
}
