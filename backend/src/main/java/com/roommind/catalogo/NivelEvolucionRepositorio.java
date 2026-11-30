package com.roommind.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a la configuracion de evolucion visual del avatar. */
public interface NivelEvolucionRepositorio extends JpaRepository<NivelEvolucion, Integer> {

    List<NivelEvolucion> findAllByOrderByNivelAsc();
}
