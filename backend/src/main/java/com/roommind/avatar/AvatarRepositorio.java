package com.roommind.avatar;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a los avatares de los jugadores. */
public interface AvatarRepositorio extends JpaRepository<Avatar, Long> {

    Optional<Avatar> findByUsuarioId(Long usuarioId);
}
