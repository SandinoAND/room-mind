package com.roommind.refugio;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al registro de entregas del refugio. */
public interface EntregaRefugioRepositorio extends JpaRepository<EntregaRefugio, Long> {

    List<EntregaRefugio> findByUsuarioIdAndPersonajeCodigoOrderByFechaDesc(
            Long usuarioId, String personajeCodigo);
}
