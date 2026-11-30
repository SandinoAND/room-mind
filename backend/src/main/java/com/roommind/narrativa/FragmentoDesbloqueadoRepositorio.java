package com.roommind.narrativa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los fragmentos narrativos desbloqueados por el jugador. */
public interface FragmentoDesbloqueadoRepositorio
        extends JpaRepository<FragmentoDesbloqueado, Long> {

    List<FragmentoDesbloqueado> findByUsuarioIdOrderByFechaDesbloqueoAsc(Long usuarioId);

    boolean existsByUsuarioIdAndLoreCodigo(Long usuarioId, String loreCodigo);
}
