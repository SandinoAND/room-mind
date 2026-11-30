package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de LogroCatalogo. */
public interface LogroCatalogoRepositorio extends JpaRepository<LogroCatalogo, String> {
}
