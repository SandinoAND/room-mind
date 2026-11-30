package com.roommind.recompensa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acceso al inventario del jugador. */
public interface ItemInventarioRepositorio extends JpaRepository<ItemInventario, Long> {

    List<ItemInventario> findByUsuarioIdOrderByFechaObtencionDesc(Long usuarioId);

    List<ItemInventario> findByUsuarioIdAndEquipadoTrue(Long usuarioId);

    Optional<ItemInventario> findByUsuarioIdAndItemCodigo(Long usuarioId, String itemCodigo);

    Optional<ItemInventario> findByIdAndUsuarioId(Long id, Long usuarioId);
}
