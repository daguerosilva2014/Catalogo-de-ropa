package com.catalogoropa.catalogo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FotoRepository extends JpaRepository<Foto, Long> {

    List<Foto> findByProducto(Producto producto);

    List<Foto> findByProductoIn(List<Producto> productos);
}
