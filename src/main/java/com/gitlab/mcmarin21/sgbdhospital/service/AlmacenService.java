package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LoteProducto;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Producto;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolicitudSurtido;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoProducto;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.*;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Almacén (RF 1.2.4 y reglas 1.1.4): catálogo de productos, surtido cuando quedan 15 piezas o menos,
 * recepción de lo surtido ya verificado (por lotes) y bajas por anomalía o caducidad.
 * Las existencias del producto las mantiene el trigger tr_lote_producto_existencias.
 */
@Service
@RequiredArgsConstructor
public class AlmacenService {

    static final int LIMITE_SURTIDO = 15;
    /** Tipos de producto que siempre traen fecha de caducidad; los insumos pueden no tenerla. */
    static final Set<String> TIPOS_CON_CADUCIDAD = Set.of("Medicamento", "Vacuna");

    private final ProductoRepository productoRepository;
    private final TipoProductoRepository tipoProductoRepository;
    private final LoteProductoRepository loteProductoRepository;
    private final SolicitudSurtidoRepository solicitudSurtidoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EntityManager entityManager;

    // ---------- Productos ----------

    @Transactional(readOnly = true)
    public List<ProductoInventarioResponse> inventario(String tipo, boolean soloAlerta) {
        String t = tipo == null ? "" : tipo.trim();
        return productoRepository.inventario(t, soloAlerta).stream().map(ProductoInventarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProductoInventarioResponse consultar(Integer idProducto) {
        return productoRepository.inventarioDe(idProducto).map(ProductoInventarioResponse::de)
                .orElseThrow(() -> noExisteProducto(idProducto));
    }

    @Transactional
    public ProductoInventarioResponse altaProducto(ProductoRequest req) {
        String nombre = req.nombre().trim();
        if (productoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new RecursoDuplicadoException("Ya existe el producto " + nombre);
        }
        TipoProducto tipo = tipoProductoRepository.findById(req.idTipoProducto())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tipo de producto " + req.idTipoProducto()));
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setIdTipoProducto(tipo);
        p.setPrecio(req.precio());
        p.setFabricante(req.fabricante().trim());
        p.setExistencias(0);
        p = productoRepository.saveAndFlush(p);
        return consultar(p.getId());
    }

    @Transactional
    public ProductoInventarioResponse actualizarProducto(Integer idProducto, ActualizacionProductoRequest req) {
        Producto p = producto(idProducto);
        if (req.nombre() != null) {
            String nombre = req.nombre().trim();
            if (productoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, idProducto)) {
                throw new RecursoDuplicadoException("Ya existe el producto " + nombre);
            }
            p.setNombre(nombre);
        }
        if (req.precio() != null) {
            p.setPrecio(req.precio());
        }
        if (req.fabricante() != null) {
            p.setFabricante(req.fabricante().trim());
        }
        productoRepository.flush();
        return consultar(idProducto);
    }

    @Transactional(readOnly = true)
    public List<LoteResponse> lotes(Integer idProducto) {
        producto(idProducto);
        return loteProductoRepository.delProducto(idProducto).stream().map(AlmacenService::lote).toList();
    }

    /** Lotes caducados con piezas: lo que el chequeo mensual debe dar de baja por caducidad. */
    @Transactional(readOnly = true)
    public List<LoteResponse> caducados() {
        return loteProductoRepository.caducados(LocalDate.now()).stream().map(AlmacenService::lote).toList();
    }

    // ---------- Surtido ----------

    @Transactional
    public SurtidoResponse solicitarSurtido(Integer idProducto, Integer cantidad, Integer idUsuario) {
        Producto p = producto(idProducto);
        if (p.getExistencias() > LIMITE_SURTIDO) {
            throw new OperacionNoPermitidaException("Solo se pide surtido con " + LIMITE_SURTIDO
                    + " piezas o menos; " + p.getNombre() + " tiene " + p.getExistencias());
        }
        if (solicitudSurtidoRepository.existsByIdProducto_IdAndEstado(idProducto, 'P')) {
            throw new OperacionNoPermitidaException("Ya hay una solicitud de surtido pendiente de " + p.getNombre());
        }
        SolicitudSurtido s = new SolicitudSurtido();
        s.setIdProducto(p);
        s.setCantidad(cantidad);
        s.setEstado('P');
        s.setFSolicitud(LocalDateTime.now());
        s.setIdUsuario(usuarioRepository.getReferenceById(idUsuario));
        return surtido(solicitudSurtidoRepository.save(s));
    }

    /** estado: P, R o C; null = todas. */
    @Transactional(readOnly = true)
    public List<SurtidoResponse> surtidos(Character estado) {
        List<SolicitudSurtido> lista = estado == null
                ? solicitudSurtidoRepository.todas()
                : solicitudSurtidoRepository.conEstado(estado);
        return lista.stream().map(AlmacenService::surtido).toList();
    }

    /**
     * Registra en el almacén lo surtido ya verificado (RF 1.1.4): producto correcto (el de la solicitud),
     * la cantidad solicitada y sin caducar.
     */
    @Transactional
    public SurtidoResponse recibirSurtido(Integer idSolicitud, RecepcionSurtidoRequest req, Integer idUsuario) {
        SolicitudSurtido s = solicitudPendiente(idSolicitud);
        Producto p = s.getIdProducto();
        if (!s.getCantidad().equals(req.cantidad())) {
            throw new OperacionNoPermitidaException("La cantidad recibida (" + req.cantidad()
                    + ") no es la solicitada (" + s.getCantidad() + ")");
        }
        LocalDate caducidad = req.fCaducidad();
        if (caducidad == null && TIPOS_CON_CADUCIDAD.contains(p.getIdTipoProducto().getTipoProducto())) {
            throw new OperacionNoPermitidaException("Falta la fecha de caducidad del lote de " + p.getNombre());
        }
        if (caducidad != null && !caducidad.isAfter(LocalDate.now())) {
            throw new OperacionNoPermitidaException("El lote está caducado (" + caducidad + "); no se registra");
        }

        String codigo = req.lote().trim().toUpperCase();
        LoteProducto lote = loteProductoRepository.findByIdProducto_IdAndLoteIgnoreCase(p.getId(), codigo)
                .map(existente -> sumar(existente, caducidad, req.cantidad()))
                .orElseGet(() -> nuevoLote(p, codigo, caducidad, req.cantidad()));
        lote = loteProductoRepository.saveAndFlush(lote);

        s.setEstado('R');
        s.setFRecepcion(LocalDateTime.now());
        s.setIdUsuarioRecibe(usuarioRepository.getReferenceById(idUsuario));
        s.setIdLote(lote);
        solicitudSurtidoRepository.save(s);
        // El trigger actualizó producto.existencias por fuera de JPA
        entityManager.refresh(p);
        return surtido(s);
    }

    @Transactional
    public SurtidoResponse cancelarSurtido(Integer idSolicitud) {
        SolicitudSurtido s = solicitudPendiente(idSolicitud);
        s.setEstado('C');
        return surtido(solicitudSurtidoRepository.save(s));
    }

    // ---------- Bajas ----------

    /** Baja de piezas de un lote por anomalía o caducidad (chequeo mensual o al vender, RF 1.1.4). */
    @Transactional
    public BajaProductoResponse darDeBajaLote(Integer idLote, BajaLoteRequest req, Integer idUsuario) {
        LoteProducto lote = loteProductoRepository.findById(idLote)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lote " + idLote));
        if (req.cantidad() > lote.getExistencias()) {
            throw new OperacionNoPermitidaException("El lote " + lote.getLote() + " solo tiene "
                    + lote.getExistencias() + " piezas");
        }
        if (req.motivo() == BajaLoteRequest.Motivo.CADUCIDAD
                && (lote.getFCaducidad() == null || !lote.getFCaducidad().isBefore(LocalDate.now()))) {
            throw new OperacionNoPermitidaException("El lote " + lote.getLote()
                    + " no está caducado; si está dañado o manipulado, dalo de baja por anomalía");
        }
        String tipo = req.motivo() == BajaLoteRequest.Motivo.CADUCIDAD ? "C" : "A";
        Integer idBaja = loteProductoRepository.darDeBaja(idLote, req.cantidad(), tipo, idUsuario);
        // El procedimiento cambió el lote y el trigger el producto por fuera de JPA
        entityManager.clear();
        return loteProductoRepository.baja(idBaja).map(BajaProductoResponse::de)
                .orElseThrow(() -> new IllegalStateException("No se encontró la baja " + idBaja));
    }

    @Transactional(readOnly = true)
    public List<BajaProductoResponse> bajas(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde)) {
            throw new OperacionNoPermitidaException("La fecha final es anterior a la inicial");
        }
        return loteProductoRepository.bajas(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay()).stream()
                .map(BajaProductoResponse::de).toList();
    }

    // ---------- Apoyo ----------

    private Producto producto(Integer idProducto) {
        return productoRepository.findById(idProducto).orElseThrow(() -> noExisteProducto(idProducto));
    }

    private static RecursoNoEncontradoException noExisteProducto(Integer idProducto) {
        return new RecursoNoEncontradoException("No existe el producto " + idProducto);
    }

    private SolicitudSurtido solicitudPendiente(Integer idSolicitud) {
        SolicitudSurtido s = solicitudSurtidoRepository.findById(idSolicitud)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud de surtido " + idSolicitud));
        if (s.getEstado() != 'P') {
            throw new OperacionNoPermitidaException("La solicitud de surtido " + idSolicitud + " ya está "
                    + estado(s.getEstado()).toLowerCase());
        }
        return s;
    }

    private static LoteProducto sumar(LoteProducto existente, LocalDate caducidad, int cantidad) {
        if (!java.util.Objects.equals(existente.getFCaducidad(), caducidad)) {
            throw new OperacionNoPermitidaException("El lote " + existente.getLote() + " ya existe con caducidad "
                    + existente.getFCaducidad() + "; revisa el código del lote");
        }
        existente.setExistencias(existente.getExistencias() + cantidad);
        return existente;
    }

    private static LoteProducto nuevoLote(Producto p, String codigo, LocalDate caducidad, int cantidad) {
        LoteProducto l = new LoteProducto();
        l.setIdProducto(p);
        l.setLote(codigo);
        l.setFCaducidad(caducidad);
        l.setExistencias(cantidad);
        l.setFRecepcion(LocalDateTime.now());
        return l;
    }

    private static LoteResponse lote(LoteProducto l) {
        boolean caducado = l.getFCaducidad() != null && l.getFCaducidad().isBefore(LocalDate.now());
        return new LoteResponse(l.getId(), l.getIdProducto().getId(), l.getIdProducto().getNombre(), l.getLote(),
                l.getFCaducidad(), caducado, l.getExistencias(), l.getFRecepcion());
    }

    private static SurtidoResponse surtido(SolicitudSurtido s) {
        return new SurtidoResponse(s.getId(), s.getIdProducto().getId(), s.getIdProducto().getNombre(),
                s.getCantidad(), estado(s.getEstado()), s.getFSolicitud(), nombre(s.getIdUsuario()),
                s.getFRecepcion(), nombre(s.getIdUsuarioRecibe()),
                s.getIdLote() == null ? null : s.getIdLote().getLote());
    }

    private static String estado(Character e) {
        return switch (e) {
            case 'P' -> "Pendiente";
            case 'R' -> "Recibida";
            default -> "Cancelada";
        };
    }

    private static String nombre(Usuario u) {
        return u == null ? null : u.getNombre() + " " + u.getApePat() + " " + u.getApeMat();
    }
}
