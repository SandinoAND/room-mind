package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de ItemCatalogo. */
public interface ItemCatalogoRepositorio extends JpaRepository<ItemCatalogo, String> {
}
