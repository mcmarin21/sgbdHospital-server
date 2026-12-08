package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.AplicacionVacuna;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Estudio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Producto;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Servicio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Tique;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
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
import java.util.Optional;
import java.util.Set;

/**
 * Caja (RF 1.2.5 a 1.2.7, reglas 1.1.5 a 1.1.7): la recepción cobra productos de la farmacia y servicios al público
 * general, y cada cobro genera un tique. Vacunas y estudios piden la CURP de la persona (no tiene que ser paciente).
 */
@Service
@RequiredArgsConstructor
public class CajaService {

    static final String TIPO_VACUNA = "Vacuna";
    static final String TIPO_SERVICIO_VACUNACION = "Vacunación";
    /** Productos que se cobran en caja; las vacunas se aplican al cobrarlas (con la CURP de la persona). */
    static final Set<String> TIPOS_PRODUCTO_VENDIBLES = Set.of("Medicamento", "Insumo", TIPO_VACUNA);
    static final String TIPO_SERVICIO_ESTUDIO = "Estudio";
    /** Servicios que se cobran sueltos en caja; los estudios piden la CURP de la persona (reglas 1.2.5). */
    static final Set<String> TIPOS_SERVICIO_COBRABLES = Set.of("Curación", "Inyección", TIPO_SERVICIO_ESTUDIO);

    private final ProductoRepository productoRepository;
    private final ServicioRepository servicioRepository;
    private final LoteProductoRepository loteProductoRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final TiqueRepository tiqueRepository;
    private final VentaRepository ventaRepository;
    private final PacienteRepository pacienteRepository;
    private final AplicacionVacunaRepository aplicacionVacunaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EstudioRepository estudioRepository;

    @Transactional(readOnly = true)
    public List<ServicioCajaResponse> servicios() {
        return servicioRepository.findByIdTipoServicio_TipoServicioInOrderByNombre(TIPOS_SERVICIO_COBRABLES).stream()
                .map(s -> new ServicioCajaResponse(s.getId(), s.getNombre(), s.getIdTipoServicio().getTipoServicio(),
                        s.getPrecio()))
                .toList();
    }

    /** Vacunas con dosis sin caducar, precio y costo total con la aplicación (reglas 1.1.6.1). */
    @Transactional(readOnly = true)
    public List<VacunaCajaResponse> vacunas() {
        BigDecimal aplicacion = servicioAplicacion().getPrecio();
        LocalDate hoy = LocalDate.now();
        return productoRepository.findByIdTipoProducto_TipoProductoOrderByNombre(TIPO_VACUNA).stream()
                .map(p -> new VacunaCajaResponse(p.getId(), p.getNombre(), p.getPrecio(), aplicacion,
                        p.getPrecio().add(aplicacion), loteProductoRepository.disponibleParaVenta(p.getId(), hoy)))
                .toList();
    }

    /**
     * Cobra los conceptos y genera el tique. Los precios salen del catálogo; los productos se dan de baja por venta
     * de sus lotes no caducados. Cada vacuna lleva su servicio de aplicación y queda registrada en el historial del
     * paciente (reglas 1.1.6.1); cada estudio queda por realizar (reglas 1.1.6.4). Si algo falla no se cobra nada.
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
        List<Producto> vacunas = new ArrayList<>();
        productos.forEach((clave, cantidad) -> {
            Producto p = producto(clave);
            if (esVacuna(p)) {
                if (cantidad > 1) {
                    throw new OperacionNoPermitidaException("Se aplica una dosis de " + p.getNombre() + " por cobro");
                }
                vacunas.add(p);
            }
            int disponible = loteProductoRepository.disponibleParaVenta(clave, hoy);
            if (cantidad > disponible) {
                throw new OperacionNoPermitidaException("No hay existencias suficientes de " + p.getNombre()
                        + ": se piden " + cantidad + " y hay " + disponible + " sin caducar");
            }
            aVender.put(p, cantidad);
        });
        Map<Servicio, Integer> aCobrar = new LinkedHashMap<>();
        List<Servicio> estudios = new ArrayList<>();
        servicios.forEach((id, cantidad) -> {
            Servicio s = servicioCobrable(id);
            if (esEstudio(s)) {
                if (cantidad > 1) {
                    throw new OperacionNoPermitidaException("Se cobra un estudio de " + s.getNombre() + " por cobro");
                }
                estudios.add(s);
            }
            aCobrar.put(s, cantidad);
        });

        ClienteRequest cliente = limpiar(req.cliente());
        if (!vacunas.isEmpty() || !estudios.isEmpty()) {
            // Vacunas y estudios: basta la CURP; los demás datos salen del paciente o de una compra anterior
            cliente = completarPorCurp(cliente);
        }
        if (!vacunas.isEmpty()) {
            aCobrar.merge(servicioAplicacion(), vacunas.size(), Integer::sum);
        }

        LocalDateTime ahora = LocalDateTime.now();
        List<Venta> ventas = new ArrayList<>();
        Map<Producto, Integer> loteDeVacuna = new LinkedHashMap<>();
        Map<Producto, Venta> ventaDeVacuna = new LinkedHashMap<>();
        for (Map.Entry<Producto, Integer> e : aVender.entrySet()) {
            Producto p = e.getKey();
            List<LoteProductoRepository.LoteUsado> lotes = descontar(p, e.getValue(), sesion.idUsuario());
            Venta v = venta(cliente, p, null, p.getPrecio(), e.getValue());
            ventas.add(v);
            if (esVacuna(p)) {
                loteDeVacuna.put(p, lotes.getFirst().getIdLote());
                ventaDeVacuna.put(p, v);
            }
        }
        Map<Servicio, Venta> ventaDeEstudio = new LinkedHashMap<>();
        for (Map.Entry<Servicio, Integer> e : aCobrar.entrySet()) {
            Venta v = venta(cliente, null, e.getKey(), e.getKey().getPrecio(), e.getValue());
            ventas.add(v);
            if (esEstudio(e.getKey())) {
                ventaDeEstudio.put(e.getKey(), v);
            }
        }

        Tique tique = new Tique();
        tique.setIdRecepcionista(recepcionista);
        tique.setFecha(ahora);
        tique.getVentas().addAll(ventaRepository.saveAll(ventas));
        tique = tiqueRepository.saveAndFlush(tique);

        for (Producto vacuna : vacunas) {
            AplicacionVacuna a = new AplicacionVacuna();
            a.setCurp(cliente.curp());
            a.setIdLote(loteProductoRepository.getReferenceById(loteDeVacuna.get(vacuna)));
            a.setIdVenta(ventaDeVacuna.get(vacuna));
            a.setFAplicacion(ahora);
            a.setIdUsuario(usuarioRepository.getReferenceById(sesion.idUsuario()));
            aplicacionVacunaRepository.save(a);
        }
        aplicacionVacunaRepository.flush();
        for (Servicio s : estudios) {
            Estudio e = new Estudio();
            e.setCurp(cliente.curp());
            e.setCorreo(cliente.correo());
            e.setIdServicio(s);
            e.setIdVenta(ventaDeEstudio.get(s));
            e.setEstado('P');
            e.setFSolicitud(ahora);
            estudioRepository.save(e);
        }
        estudioRepository.flush();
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

    private Producto producto(Integer clave) {
        Producto p = productoRepository.findById(clave)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto " + clave));
        String tipo = p.getIdTipoProducto().getTipoProducto();
        if (!TIPOS_PRODUCTO_VENDIBLES.contains(tipo)) {
            throw new OperacionNoPermitidaException(p.getNombre() + " (" + tipo.toLowerCase() + ") no se vende en caja");
        }
        return p;
    }

    private static boolean esVacuna(Producto p) {
        return TIPO_VACUNA.equals(p.getIdTipoProducto().getTipoProducto());
    }

    private Servicio servicioAplicacion() {
        return servicioRepository.findFirstByIdTipoServicio_TipoServicioOrderById(TIPO_SERVICIO_VACUNACION)
                .orElseThrow(() -> new IllegalStateException("Falta el servicio de aplicación de vacuna en el catálogo"));
    }

    private static boolean esEstudio(Servicio s) {
        return TIPO_SERVICIO_ESTUDIO.equals(s.getIdTipoServicio().getTipoServicio());
    }

    /**
     * Datos de una persona por su CURP, para llenar el cobro: si es paciente registrado, los de su registro; si no, los
     * de su última compra con esa CURP.
     */
    @Transactional(readOnly = true)
    public ClienteResponse cliente(String curp) {
        String c = curp.trim().toUpperCase();
        return pacienteRepository.findById(c).map(CajaService::delPaciente)
                .or(() -> ventaRepository.findFirstByCurpOrderByIdDesc(c).map(CajaService::deVenta))
                .orElseThrow(() -> new RecursoNoEncontradoException("No hay datos de la CURP " + c
                        + ": no es paciente ni ha comprado antes; captura sus datos"));
    }

    /**
     * Vacunas y estudios piden la CURP de la persona; no tiene que ser paciente registrado. Si es paciente, sus datos
     * salen del registro. Si no, lo capturado se completa con su última compra con esa CURP, y deben quedar nombre,
     * apellido paterno y teléfono.
     */
    private ClienteRequest completarPorCurp(ClienteRequest c) {
        if (c == null || c.curp() == null) {
            throw new OperacionNoPermitidaException("Las vacunas y los estudios requieren la CURP de la persona");
        }
        Optional<Paciente> paciente = pacienteRepository.findById(c.curp());
        if (paciente.isPresent()) {
            ClienteResponse p = delPaciente(paciente.get());
            return new ClienteRequest(p.nombre(), p.apePat(), p.apeMat(), p.telefono(), p.curp(), p.correo());
        }
        ClienteResponse anterior = ventaRepository.findFirstByCurpOrderByIdDesc(c.curp()).map(CajaService::deVenta)
                .orElse(null);
        ClienteRequest completo = anterior == null ? c : new ClienteRequest(
                primero(c.nombre(), anterior.nombre()), primero(c.apePat(), anterior.apePat()),
                primero(c.apeMat(), anterior.apeMat()), primero(c.telefono(), anterior.telefono()), c.curp(), c.correo());
        if (completo.nombre() == null || completo.apePat() == null || completo.telefono() == null) {
            throw new OperacionNoPermitidaException("La CURP " + c.curp() + " no es de un paciente registrado: "
                    + "captura nombre, apellido paterno y teléfono de la persona");
        }
        return completo;
    }

    private static ClienteResponse delPaciente(Paciente p) {
        Usuario u = p.getIdUsuario();
        return new ClienteResponse(p.getCurp(), u.getNombre(), u.getApePat(), u.getApeMat(), p.getTelefono(),
                p.getCorreo(), true);
    }

    private static ClienteResponse deVenta(Venta v) {
        return new ClienteResponse(v.getCurp(), v.getNombre(), v.getApePat(), v.getApeMat(), v.getTelCliente(),
                null, false);
    }

    private static String primero(String capturado, String anterior) {
        return capturado != null ? capturado : anterior;
    }

    private Servicio servicioCobrable(Integer id) {
        Servicio s = servicioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el servicio " + id));
        if (!TIPOS_SERVICIO_COBRABLES.contains(s.getIdTipoServicio().getTipoServicio())) {
            throw new OperacionNoPermitidaException(s.getNombre()
                    + " no se cobra suelto en caja: solo curaciones, inyecciones y estudios (la aplicación de vacuna se agrega"
                    + " sola al cobrar la vacuna)");
        }
        return s;
    }

    private List<LoteProductoRepository.LoteUsado> descontar(Producto p, int cantidad, Integer idUsuario) {
        try {
            return loteProductoRepository.descontar(p.getId(), cantidad, idUsuario);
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
                texto(c.telefono()), curp == null ? null : curp.toUpperCase(), texto(c.correo()));
        boolean vacio = limpio.nombre() == null && limpio.apePat() == null && limpio.apeMat() == null
                && limpio.telefono() == null && limpio.curp() == null && limpio.correo() == null;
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
