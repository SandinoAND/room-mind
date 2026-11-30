package com.roommind.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de niveles de dificultad, ordenados por exigencia. */
public interface NivelDificultadRepositorio extends JpaRepository<NivelDificultad, String> {

    List<NivelDificultad> findAllByOrderByOrdenAsc();
}
