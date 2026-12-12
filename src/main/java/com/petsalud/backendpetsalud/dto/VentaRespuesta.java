package com.petsalud.backendpetsalud.dto;

import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.entity.Producto;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Representacion de una venta sin exponer datos personales innecesarios.
 */
@Schema(description = "Informacion de la venta y sus productos")
@Relation(itemRelation = "venta", collectionRelation = "ventas")
public record VentaRespuesta(
        Long id,
        LocalDateTime fecha,
        BigDecimal total,
        @Schema(nullable = true)
        UsuarioResumen usuario,
        List<Producto> productos
) {
    public static VentaRespuesta desde(Venta venta) {
        if (venta == null) {
            return null;
        }
        return new VentaRespuesta(
                venta.getId(),
                venta.getFecha(),
                venta.getTotal(),
                UsuarioResumen.desde(venta.getUsuario()),
                venta.getProductos()
        );
    }
}
