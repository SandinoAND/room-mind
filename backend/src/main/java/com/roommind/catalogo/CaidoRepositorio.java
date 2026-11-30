package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de Caido. */
public interface CaidoRepositorio extends JpaRepository<Caido, String> {
}
