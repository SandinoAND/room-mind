package com.roommind.avatar;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al historial de evolucion del avatar. */
public interface HistorialAvatarRepositorio extends JpaRepository<HistorialAvatar, Long> {

    List<HistorialAvatar> findByAvatarIdOrderByFechaAsc(Long avatarId);
}
