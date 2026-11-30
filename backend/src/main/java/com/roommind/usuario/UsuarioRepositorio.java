package com.roommind.usuario;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso a las cuentas de usuario. */
public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);
}
