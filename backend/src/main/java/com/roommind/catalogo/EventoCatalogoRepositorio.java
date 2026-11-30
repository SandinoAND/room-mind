package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de eventos especiales. */
public interface EventoCatalogoRepositorio extends JpaRepository<EventoCatalogo, String> {
}
