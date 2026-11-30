package com.roommind.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo narrativo del mundo. */
public interface FragmentoLoreRepositorio extends JpaRepository<FragmentoLore, String> {

    List<FragmentoLore> findAllByOrderByOrdenAsc();
}
