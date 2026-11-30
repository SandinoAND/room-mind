package com.roommind.objetivo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al historial de intentos de mazmorra. */
public interface IntentoMazmorraRepositorio extends JpaRepository<IntentoMazmorra, Long> {

    List<IntentoMazmorra> findByObjetivoIdOrderByNumeroAsc(Long objetivoId);
}
