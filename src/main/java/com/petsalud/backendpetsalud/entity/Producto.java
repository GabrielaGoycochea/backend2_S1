package com.petsalud.backendpetsalud.entity;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import org.springframework.hateoas.server.core.Relation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "productos")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Relation(itemRelation = "producto", collectionRelation = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    @Schema(nullable = true)
    private String descripcion;

    private BigDecimal precio;

    private Integer stock;

    @Schema(nullable = true)
    private String categoria;


    @ManyToOne
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;
}

