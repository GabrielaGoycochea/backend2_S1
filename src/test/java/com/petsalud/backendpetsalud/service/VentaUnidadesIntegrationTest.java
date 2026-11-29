package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.security.AutorizacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Semana 6 - Falso negativo detectado con la base de datos real.
 * En VentaServiceImplTest el repositorio era un mock que devolvia lo que la prueba le indicaba, por eso
 * nunca aparecio que findAllById elimina los ID repetidos. Aqui el servicio usa los repositorios reales
 * con H2: si alguien vuelve a contar los productos por la cantidad de ID, esta prueba falla.
 * Solo se simula AutorizacionService, que depende del usuario autenticado y tiene sus propias pruebas.
 */
@Tag("integration")
@DataJpaTest(properties = "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect")
@Import(VentaServiceImpl.class)
@DisplayName("Venta con H2: unidades repetidas del mismo producto")
class VentaUnidadesIntegrationTest {

    @Autowired private VentaService ventaService;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private VentaRepository ventaRepository;
    @Autowired private TestEntityManager em;
    @MockBean private AutorizacionService autorizacionService;

    private Long clienteId;
    private Long collarId;

    @BeforeEach
    void prepararDatos() {
        Usuario cliente = em.persist(Usuario.builder()
                .email("ana@prueba.cl").password("hash")
                .nombre("Ana").apellido("Rojas").direccion("Av. Libertad 123")
                .rol(Rol.CLIENTE).build());
        Producto collar = em.persist(Producto.builder()
                .nombre("Collar").precio(new BigDecimal("5990")).stock(5).build());
        em.flush();
        clienteId = cliente.getId();
        collarId = collar.getId();
    }

    @Test
    @DisplayName("Dos unidades del mismo producto: la venta se guarda con 2 unidades y el stock baja de 5 a 3")
    void mismoProductoDosVeces_guardaDosUnidadesYDescuentaStock() {
        // Act
        Venta venta = ventaService.realizarVenta(clienteId, List.of(collarId, collarId));
        em.flush();
        em.clear();

        // Assert: se lee de nuevo desde la base, no desde el objeto en memoria
        Venta guardada = ventaRepository.findById(venta.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("11980").compareTo(guardada.getTotal()));
        assertEquals(2, guardada.getProductos().size());
        assertEquals(3, productoRepository.findById(collarId).orElseThrow().getStock());
    }

    @Test
    @DisplayName("Pedir 6 unidades con 5 en stock se rechaza y el stock queda intacto")
    void unidadesSuperanElStock_seRechazaYNoDescuenta() {
        // Act
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(clienteId,
                        List.of(collarId, collarId, collarId, collarId, collarId, collarId)));
        em.clear();

        // Assert
        assertEquals("El producto Collar solo tiene 5 unidades disponibles", error.getMessage());
        assertEquals(5, productoRepository.findById(collarId).orElseThrow().getStock());
        assertEquals(0, ventaRepository.count());
    }
}
