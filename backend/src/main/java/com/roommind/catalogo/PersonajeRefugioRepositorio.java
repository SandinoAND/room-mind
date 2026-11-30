package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de PersonajeRefugio. */
public interface PersonajeRefugioRepositorio extends JpaRepository<PersonajeRefugio, String> {
}
