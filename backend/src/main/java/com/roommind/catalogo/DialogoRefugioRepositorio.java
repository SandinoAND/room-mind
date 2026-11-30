package com.roommind.catalogo;

import com.roommind.shared.Enums;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los dialogos de los personajes del refugio. */
public interface DialogoRefugioRepositorio extends JpaRepository<DialogoRefugio, Long> {

    List<DialogoRefugio> findByPersonajeCodigoAndEstado(String personajeCodigo,
                                                        Enums.EstadoAnimo estado);
}
