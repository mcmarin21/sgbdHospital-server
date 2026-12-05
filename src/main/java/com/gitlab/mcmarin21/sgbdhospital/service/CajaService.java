package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Producto;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Servicio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Tique;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Venta;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.*;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Caja (RF 1.2.5 a 1.2.7, reglas 1.1.5 a 1.1.7): la recepción cobra productos de la farmacia y servicios al público
 * general, y cada cobro genera un tique. Vacunas y estudios se cobran en sus propios módulos.
 */
@Service
@RequiredArgsConstructor
public class CajaService {

    /** Productos de la farmacia que se venden en caja; las vacunas se cobran al aplicarlas. */
    static final Set<String> TIPOS_PRODUCTO_VENDIBLES = Set.of("Medicamento", "Insumo");
    /** Servicios que se cobran en caja sin más registro (reglas 1.2.5). */
    static final Set<String> TIPOS_SERVICIO_COBRABLES = Set.of("Curación", "Inyección");

    private final ProductoRepository productoRepository;
    private final ServicioRepository servicioRepository;
    private final LoteProductoRepository loteProductoRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final TiqueRepository tiqueRepository;
    private final VentaRepository ventaRepository;

    @Transactional(readOnly = true)
    public List<ServicioCajaResponse> servicios() {
        return servicioRepository.findByIdTipoServicio_TipoServicioInOrderByNombre(TIPOS_SERVICIO_COBRABLES).stream()
                .map(s -> new ServicioCajaResponse(s.getId(), s.getNombre(), s.getIdTipoServicio().getTipoServicio(),
                        s.getPrecio()))
                .toList();
    }

    /**
     * Cobra los conceptos y genera el tique. Los precios salen del catálogo; los productos se dan de baja por venta
     * de sus lotes no caducados. Si algo falla no se cobra nada.
     */
    @Transactional
    public TiqueResponse cobrar(VentaRequest req, Sesion sesion) {
        Recepcionista recepcionista = recepcionistaRepository.findByIdEmpleado_Id(sesion.idEmpleado())
                .orElseThrow(() -> new OperacionNoPermitidaException("Solo una recepcionista puede cobrar en caja"));

        // Un producto o servicio repetido se cobra como un solo concepto
        Map<Integer, Integer> productos = new LinkedHashMap<>();
        Map<Integer, Integer> servicios = new LinkedHashMap<>();
        for (ConceptoVentaRequest c : req.conceptos()) {
            if (c.claveProducto() != null) {
                productos.merge(c.claveProducto(), c.cantidad(), Integer::sum);
            } else {
                servicios.merge(c.idServicio(), c.cantidad(), Integer::sum);
            }
        }

        // Validar todo antes de tocar el inventario
        LocalDate hoy = LocalDate.now();
        Map<Producto, Integer> aVender = new LinkedHashMap<>();
        productos.forEach((clave, cantidad) -> {
            Producto p = productoVendible(clave);
            int disponible = loteProductoRepository.disponibleParaVenta(clave, hoy);
            if (cantidad > disponible) {
                throw new OperacionNoPermitidaException("No hay existencias suficientes de " + p.getNombre()
                        + ": se piden " + cantidad + " y hay " + disponible + " sin caducar");
            }
            aVender.put(p, cantidad);
        });
        Map<Servicio, Integer> aCobrar = new LinkedHashMap<>();
        servicios.forEach((id, cantidad) -> aCobrar.put(servicioCobrable(id), cantidad));

        ClienteRequest cliente = limpiar(req.cliente());
        List<Venta> ventas = new ArrayList<>();
        aVender.forEach((p, cantidad) -> {
            descontar(p, cantidad, sesion.idUsuario());
            ventas.add(venta(cliente, p, null, p.getPrecio(), cantidad));
        });
        aCobrar.forEach((s, cantidad) -> ventas.add(venta(cliente, null, s, s.getPrecio(), cantidad)));

        Tique tique = new Tique();
        tique.setIdRecepcionista(recepcionista);
        tique.setFecha(LocalDateTime.now());
        tique.getVentas().addAll(ventaRepository.saveAll(ventas));
        tique = tiqueRepository.saveAndFlush(tique);
        return tique(tique.getId());
    }

    /** Operaciones realizadas en caja entre dos fechas (inclusive). */
    @Transactional(readOnly = true)
    public List<TiqueResumenResponse> tiques(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new OperacionNoPermitidaException("La fecha final es anterior a la inicial");
        }
        return tiqueRepository.entre(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay()).stream()
                .map(TiqueResumenResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public TiqueResponse tique(Integer folio) {
        TiqueRepository.TiqueResumen t = tiqueRepository.resumen(folio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tique " + folio));
        List<Venta> ventas = ventaRepository.delTique(folio);
        List<TiqueResponse.Concepto> conceptos = ventas.stream().map(CajaService::concepto).toList();
        BigDecimal total = conceptos.stream().map(TiqueResponse.Concepto::importe).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TiqueResponse(t.getFolio(), t.getFecha(), t.getRecepcionista(), t.getVentanilla(),
                ventas.isEmpty() ? null : cliente(ventas.getFirst()), conceptos, total);
    }

    // ---------- Apoyo ----------

    private Producto productoVendible(Integer clave) {
        Producto p = productoRepository.findById(clave)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto " + clave));
        String tipo = p.getIdTipoProducto().getTipoProducto();
        if (!TIPOS_PRODUCTO_VENDIBLES.contains(tipo)) {
            throw new OperacionNoPermitidaException(p.getNombre() + " es " + tipo.toLowerCase()
                    + "; las vacunas se cobran al registrar su aplicación");
        }
        return p;
    }

    private Servicio servicioCobrable(Integer id) {
        Servicio s = servicioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el servicio " + id));
        if (!TIPOS_SERVICIO_COBRABLES.contains(s.getIdTipoServicio().getTipoServicio())) {
            throw new OperacionNoPermitidaException(s.getNombre()
                    + " no se cobra en caja; solo curaciones e inyecciones");
        }
        return s;
    }

    private void descontar(Producto p, int cantidad, Integer idUsuario) {
        try {
            loteProductoRepository.descontar(p.getId(), cantidad, idUsuario);
        } catch (DataAccessException e) {
            // Otra venta tomó las piezas entre la validación y el descuento (el procedimiento ya deshizo todo)
            throw new OperacionNoPermitidaException("No hay existencias suficientes de " + p.getNombre());
        }
    }

    private static Venta venta(ClienteRequest c, Producto p, Servicio s, BigDecimal precio, int cantidad) {
        Venta v = new Venta();
        v.setIdProducto(p);
        v.setIdServicio(s);
        v.setCantidad(cantidad);
        v.setSubtotal(precio.multiply(BigDecimal.valueOf(cantidad)));
        if (c != null) {
            v.setNombre(c.nombre());
            v.setApePat(c.apePat());
            v.setApeMat(c.apeMat());
            v.setTelCliente(c.telefono());
            v.setCurp(c.curp());
        }
        return v;
    }

    /** Quita espacios, deja en null lo vacío y la CURP en mayúsculas; sin ningún dato, no hay cliente. */
    static ClienteRequest limpiar(ClienteRequest c) {
        if (c == null) {
            return null;
        }
        String curp = texto(c.curp());
        ClienteRequest limpio = new ClienteRequest(texto(c.nombre()), texto(c.apePat()), texto(c.apeMat()),
                texto(c.telefono()), curp == null ? null : curp.toUpperCase());
        boolean vacio = limpio.nombre() == null && limpio.apePat() == null && limpio.apeMat() == null
                && limpio.telefono() == null && limpio.curp() == null;
        return vacio ? null : limpio;
    }

    private static String texto(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static TiqueResponse.Concepto concepto(Venta v) {
        boolean esProducto = v.getIdProducto() != null;
        Integer clave = esProducto ? v.getIdProducto().getId() : v.getIdServicio().getId();
        String nombre = esProducto ? v.getIdProducto().getNombre() : v.getIdServicio().getNombre();
        BigDecimal unitario = v.getSubtotal().divide(BigDecimal.valueOf(v.getCantidad()), 2,
                java.math.RoundingMode.HALF_UP);
        return new TiqueResponse.Concepto(esProducto ? "Producto" : "Servicio", clave, nombre, v.getCantidad(),
                unitario, v.getSubtotal());
    }

    private static TiqueResponse.Cliente cliente(Venta v) {
        if (v.getNombre() == null && v.getApePat() == null && v.getApeMat() == null
                && v.getTelCliente() == null && v.getCurp() == null) {
            return null;
        }
        return new TiqueResponse.Cliente(v.getNombre(), v.getApePat(), v.getApeMat(), v.getTelCliente(), v.getCurp());
    }
}
