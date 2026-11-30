package com.roommind.recompensa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los logros desbloqueados. */
public interface LogroUsuarioRepositorio extends JpaRepository<LogroUsuario, Long> {

    List<LogroUsuario> findByUsuarioIdOrderByFechaDesbloqueoDesc(Long usuarioId);

    boolean existsByUsuarioIdAndLogroCodigo(Long usuarioId, String logroCodigo);
}
