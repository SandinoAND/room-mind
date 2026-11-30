package com.roommind.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las tareas sugeridas por categoria. */
public interface PlantillaTareaRepositorio extends JpaRepository<PlantillaTarea, Long> {

    List<PlantillaTarea> findByCategoriaCodigo(String categoriaCodigo);
}
