package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.exception.RecursoNoEncontradoException;
import org.springframework.transaction.annotation.Transactional;
import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.security.AutorizacionService;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import com.petsalud.backendpetsalud.service.VentaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VentaServiceImpl implements VentaService {

    @Autowired
    private VentaRepository ventaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private AutorizacionService autorizacionService;

    @Override
    @Transactional
    public Venta realizarVenta(Long usuarioId, List<Long> productosIds) {
        autorizacionService.verificarPersonalOPropietario(usuarioId);
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        // Semana 4: antes de vender se validan los datos y el rol del usuario
        validarDatosCompletos(usuario);
        validarRolAutorizado(usuario);

        // Semana 6: una venta sin productos no es una transaccion valida
        if (productosIds == null || productosIds.isEmpty()) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto");
        }

        // Semana 6: cada ID repetido es una unidad mas del mismo producto. findAllById devuelve
        // un solo producto por ID, asi que se consulta cada ID una vez y se cuentan las unidades.
        if (productosIds.stream().anyMatch(id -> id == null)) {
            throw new IllegalArgumentException("Los identificadores de productos no pueden ser nulos");
        }

        Map<Long, Long> unidadesPorProducto = productosIds.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));

        List<Producto> productos = productoRepository.findAllById(new ArrayList<>(unidadesPorProducto.keySet()));

        if (productos.size() != unidadesPorProducto.size()) {
            throw new RecursoNoEncontradoException("Algunos productos no fueron encontrados");
        }

        // Validar todo el stock antes de descontar
        for (Producto producto : productos) {
            long unidades = unidadesPorProducto.get(producto.getId());
            if (producto.getStock() == null || producto.getStock() <= 0) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " no tiene stock disponible");
            }
            if (producto.getStock() < unidades) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " solo tiene "
                        + producto.getStock() + " unidades disponibles");
            }
        }

        BigDecimal total = BigDecimal.ZERO;
        for (Producto producto : productos) {
            long unidades = unidadesPorProducto.get(producto.getId());
            producto.setStock(producto.getStock() - (int) unidades);
            productoRepository.save(producto);
            total = total.add(producto.getPrecio().multiply(BigDecimal.valueOf(unidades)));
        }

        // El detalle conserva una entrada por unidad, en el orden en que llegaron
        Map<Long, Producto> productoPorId = productos.stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        List<Producto> detalle = new ArrayList<>();
        for (Long id : productosIds) {
            detalle.add(productoPorId.get(id));
        }

        Venta venta = Venta.builder()
                .usuario(usuario)
                .productos(detalle)
                .total(total)
                .fecha(LocalDateTime.now())
                .build();

        return ventaRepository.save(venta);
    }

    @Override
    public Optional<Venta> obtenerVentaPorId(Long id) {
        Optional<Venta> resultado = ventaRepository.findById(id);

        resultado.ifPresent(venta ->
                autorizacionService.verificarPropietarioOAdmin(
                        venta.getUsuario().getId()
                )
        );

        return resultado;
    }

    @Override
    public List<Venta> listarVentasPorUsuario(Long usuarioId) {
        autorizacionService.verificarPropietarioOAdmin(usuarioId);
        return ventaRepository.findByUsuarioId(usuarioId);
    }

    @Override
    public List<Venta> listarTodasLasVentas() {
        Usuario usuario = autorizacionService.obtenerUsuarioAutenticado();

        if (usuario.getRol() != com.petsalud.backendpetsalud.entity.Rol.ADMIN) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Solo un administrador puede consultar todas las ventas");
        }

        return ventaRepository.findAll();
    }

    // Semana 4: el usuario de la venta debe tener nombre, apellido, email y direccion
    private void validarDatosCompletos(Usuario usuario) {
        if (estaVacio(usuario.getNombre())) {
            throw new IllegalArgumentException("El usuario no tiene nombre registrado");
        }
        if (estaVacio(usuario.getApellido())) {
            throw new IllegalArgumentException("El usuario no tiene apellido registrado");
        }
        if (estaVacio(usuario.getEmail())) {
            throw new IllegalArgumentException("El usuario no tiene email registrado");
        }
        if (estaVacio(usuario.getDireccion())) {
            throw new IllegalArgumentException("El usuario no tiene direccion registrada");
        }
    }

    // Semana 4: solo los roles ADMIN y CLIENTE pueden realizar ventas
    private void validarRolAutorizado(Usuario usuario) {
        if (usuario.getRol() != Rol.ADMIN && usuario.getRol() != Rol.CLIENTE) {
            throw new AccessDeniedException("Solo usuarios con rol ADMIN o CLIENTE pueden realizar ventas");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}