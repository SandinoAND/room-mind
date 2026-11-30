package com.roommind.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al catalogo de ClaseAvatar. */
public interface ClaseAvatarRepositorio extends JpaRepository<ClaseAvatar, String> {
}
