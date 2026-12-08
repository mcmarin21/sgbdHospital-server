package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CambioContrasenaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CatalogoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PadecimientoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.CredencialesInvalidasException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import com.gitlab.mcmarin21.sgbdhospital.util.PacienteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PacienteService {

    public static final String MOTIVO_BAJA_VOLUNTARIA = "Baja voluntaria";

    private static final LocalDateTime SIN_LIMITE_INFERIOR = LocalDate.of(1900, 1, 1).atStartOfDay();
    private static final LocalDateTime SIN_LIMITE_SUPERIOR = LocalDate.of(9999, 12, 31).atStartOfDay();

    private final PacienteRepository pacienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final DireccionRepository direccionRepository;
    private final TipoSangreRepository tipoSangreRepository;
    private final AlergiaRepository alergiaRepository;
    private final EnfermedadCronicaRepository enfermedadCronicaRepository;
    private final AlergiaPacienteRepository alergiaPacienteRepository;
    private final EnfermedadcPacienteRepository enfermedadcPacienteRepository;
    private final TipoAlergiaRepository tipoAlergiaRepository;
    private final TipoEnfermedadcRepository tipoEnfermedadcRepository;
    private final MotivoBajaRepository motivoBajaRepository;
    private final CitaRepository citaRepository;
    private final EmpleadoRepository empleadoRepository;
    private final EstadoCitaRepository estadoCitaRepository;
    private final NotificacionService notificacionService;

    /**
     * RF 1.2.1: no se puede registrar dos veces la misma CURP, salvo que el paciente se haya dado de
     * baja él mismo; en ese caso se reactiva su registro con los datos nuevos. Si lo dio de baja la
     * administración ya no puede volver a registrarse.
     */
    @Transactional
    public PacienteResponse registrar(RegistroPacienteRequest req) {
        String curp = req.curp().toUpperCase(Locale.ROOT);
        String correo = req.correo().trim().toLowerCase(Locale.ROOT);

        if (empleadoRepository.existsByCurpEmplIgnoreCaseAndActivoTrue(curp)) {
            throw new OperacionNoPermitidaException(
                    "La CURP " + curp + " es de un empleado del hospital; un empleado no puede registrarse como paciente");
        }
        Paciente paciente = pacienteRepository.findById(curp).orElse(null);
        if (paciente != null && paciente.getFBaja() == null) {
            throw new RecursoDuplicadoException("Ya existe un paciente con la CURP " + curp);
        }
        if (paciente != null && !esBajaVoluntaria(paciente)) {
            throw new OperacionNoPermitidaException(
                    "El paciente con CURP " + curp + " fue dado de baja por la administración y no puede volver a registrarse");
        }
        // El correo se puede repetir: un menor usa el de su padre, madre o tutor (el login es con CURP)
        TipoSangre tipoSangre = tipoSangre(req.tipoSangre());

        boolean reactivacion = paciente != null;
        Usuario usuario = reactivacion ? paciente.getIdUsuario() : new Usuario();
        usuario.setNombre(req.nombre().trim());
        usuario.setApePat(req.apePat().trim());
        usuario.setApeMat(req.apeMat().trim());
        usuario.setContrasena(req.contrasena());
        usuario.setTipoUsuario(TipoUsuario.PACIENTE);
        usuario = usuarioRepository.save(usuario);

        Direccion direccion;
        if (reactivacion) {
            direccion = paciente.getIdDireccion();
            PacienteMapper.copiar(req.direccion(), direccion);
        } else {
            direccion = direccionRepository.save(PacienteMapper.toDireccion(req.direccion()));
            paciente = new Paciente();
            paciente.setCurp(curp);
        }

        paciente.setIdUsuario(usuario);
        paciente.setIdDireccion(direccion);
        paciente.setIdTipoSangre(tipoSangre);
        paciente.setFNac(req.fNac());
        paciente.setTutor(textoOpcional(req.tutor()));
        paciente.setTelefono(req.telefono());
        paciente.setCorreo(correo);
        paciente.setFBaja(null);
        paciente.setIdMotivoBaja(null);
        paciente = pacienteRepository.save(paciente);

        return respuesta(paciente);
    }

    @Transactional(readOnly = true)
    public PacienteResponse login(LoginPacienteRequest req) {
        Paciente paciente = pacienteRepository.findById(req.curp().trim().toUpperCase(Locale.ROOT))
                .orElseThrow(CredencialesInvalidasException::new);

        if (paciente.getFBaja() != null || !coincide(req.contrasena(), paciente.getIdUsuario().getContrasena())) {
            throw new CredencialesInvalidasException();
        }
        return respuesta(paciente);
    }

    @Transactional(readOnly = true)
    public PacienteResponse consultar(String curp) {
        return respuesta(buscar(curp));
    }

    /**
     * RF 1.2.1: el paciente cambia dirección, correo, teléfono, tipo de sangre, alergias y
     * enfermedades crónicas. Si ya cumplió 18 años y tenía tutor, al cambiar correo y teléfono
     * se elimina el tutor y vuelve a poder agendar.
     */
    @Transactional
    public PacienteResponse actualizar(String curpPaciente, ActualizacionPacienteRequest req) {
        Paciente paciente = buscarActivo(curpPaciente);
        String curp = paciente.getCurp();

        if (req.correo() != null) {
            paciente.setCorreo(req.correo().trim().toLowerCase(Locale.ROOT));
        }
        if (req.telefono() != null) {
            paciente.setTelefono(req.telefono());
        }
        if (req.tipoSangre() != null) {
            paciente.setIdTipoSangre(tipoSangre(req.tipoSangre()));
        }
        if (req.direccion() != null) {
            PacienteMapper.copiar(req.direccion(), paciente.getIdDireccion());
        }
        if (ReglasPaciente.tieneActualizacionPendiente(paciente) && req.correo() != null && req.telefono() != null) {
            paciente.setTutor(null);
        }
        if (req.alergias() != null) {
            reemplazarAlergias(paciente, req.alergias());
        }
        if (req.enfermedadesCronicas() != null) {
            reemplazarEnfermedades(paciente, req.enfermedadesCronicas());
        }
        return respuesta(paciente);
    }

    /** RF 1.2.2: el paciente consulta sus citas y las filtra por fecha (días completos) o estatus. */
    @Transactional(readOnly = true)
    public List<CitaPacienteResponse> citas(String curpPaciente, LocalDate desde, LocalDate hasta, String estado) {
        Paciente paciente = buscar(curpPaciente);
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new OperacionNoPermitidaException("La fecha 'desde' debe ser anterior o igual a 'hasta'");
        }
        String filtroEstado = "";
        if (estado != null && !estado.isBlank()) {
            filtroEstado = estadoCitaRepository.findByEstadoIgnoreCase(estado.trim())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el estado de cita '" + estado.trim() + "'"))
                    .getEstado();
        }

        return citaRepository.findDelPaciente(
                        paciente.getCurp(),
                        desde == null ? SIN_LIMITE_INFERIOR : desde.atStartOfDay(),
                        hasta == null ? SIN_LIMITE_SUPERIOR : hasta.plusDays(1).atStartOfDay(),
                        filtroEstado).stream()
                .map(c -> new CitaPacienteResponse(
                        c.getIdCita(), c.getFecha(), c.getFAgendada(), c.getEstado(),
                        c.getCedulaProfesional(), c.getNombreDoctor(), c.getEspecialidad(),
                        c.getPiso(), c.getConsultorio(), c.getIdLineaPago(), c.getImporte(),
                        c.getEstadoPago(), c.getFVencimiento(), c.getFPago(), c.getMontoReembolsado()))
                .toList();
    }

    /** RF 1.2.1: el paciente se da de baja solo si no tiene citas agendadas, pagadas o por pagar. */
    @Transactional
    public PacienteResponse darDeBaja(String curpPaciente, BajaPacienteRequest req) {
        Paciente paciente = buscarActivo(curpPaciente);
        if (!coincide(req.contrasena(), paciente.getIdUsuario().getContrasena())) {
            throw new CredencialesInvalidasException();
        }
        if (citaRepository.existsByCurp_CurpAndIdEstadoCita_EstadoIn(paciente.getCurp(), EstadosCita.PENDIENTES)) {
            throw new OperacionNoPermitidaException(
                    "Tienes citas agendadas (pagadas o por pagar); cancélalas antes de darte de baja");
        }

        paciente.setFBaja(LocalDate.now());
        paciente.setIdMotivoBaja(motivoBajaRepository.findByMotivoIgnoreCase(MOTIVO_BAJA_VOLUNTARIA)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el motivo de baja '" + MOTIVO_BAJA_VOLUNTARIA + "'")));
        notificacionService.bajaVoluntaria(paciente);
        return respuesta(paciente);
    }

    /** El paciente cambia su contraseña; debe confirmar la actual y la nueva debe ser distinta. */
    @Transactional
    public void cambiarContrasena(String curpPaciente, CambioContrasenaRequest req) {
        Paciente paciente = buscarActivo(curpPaciente);
        Usuario usuario = paciente.getIdUsuario();
        if (!coincide(req.contrasenaActual(), usuario.getContrasena())) {
            throw new OperacionNoPermitidaException("La contraseña actual no es correcta");
        }
        if (coincide(req.contrasenaNueva(), usuario.getContrasena())) {
            throw new OperacionNoPermitidaException("La contraseña nueva debe ser distinta de la actual");
        }
        usuario.setContrasena(req.contrasenaNueva());
    }

    // ---------- Alergias y enfermedades crónicas ----------

    /** Tipo para lo que el paciente agrega sin tipo. */
    static final String TIPO_OTRA = "Otra";

    /**
     * Agrega una alergia al paciente por nombre. Si ya está en el catálogo (sin importar mayúsculas) solo se asocia; si
     * no, se agrega al catálogo con el tipo indicado o "Otra". Si ya la tenía no pasa nada. Devuelve sus alergias.
     */
    @Transactional
    public List<CatalogoResponse> agregarAlergia(String curpPaciente, PadecimientoRequest req) {
        Paciente paciente = buscarActivo(curpPaciente);
        String nombre = nombrePadecimiento(req.nombre());
        Alergia alergia = alergiaRepository.findFirstByAlergiaIgnoreCase(nombre).orElseGet(() -> {
            Alergia nueva = new Alergia();
            nueva.setAlergia(nombre);
            nueva.setIdTipoAlergia(tipoDe(req.tipo(), tipoAlergiaRepository::findFirstByTipoIgnoreCase,
                    () -> tipoAlergiaRepository.findAllByOrderByTipoAsc().stream().map(TipoAlergia::getTipo).toList(),
                    "alergia"));
            return alergiaRepository.save(nueva);
        });
        AlergiaPacienteId id = new AlergiaPacienteId(alergia.getId(), paciente.getCurp());
        if (!alergiaPacienteRepository.existsById(id)) {
            alergiaPacienteRepository.save(new AlergiaPaciente(id, alergia, paciente));
        }
        return alergias(paciente);
    }

    /** Quita una alergia del paciente (sigue en el catálogo). Si no la tenía no pasa nada. Devuelve sus alergias. */
    @Transactional
    public List<CatalogoResponse> quitarAlergia(String curpPaciente, Integer idAlergia) {
        Paciente paciente = buscarActivo(curpPaciente);
        alergiaPacienteRepository.findById(new AlergiaPacienteId(idAlergia, paciente.getCurp()))
                .ifPresent(alergiaPacienteRepository::delete);
        return alergias(paciente);
    }

    /** Igual que {@link #agregarAlergia} para enfermedades crónicas. */
    @Transactional
    public List<CatalogoResponse> agregarEnfermedad(String curpPaciente, PadecimientoRequest req) {
        Paciente paciente = buscarActivo(curpPaciente);
        String nombre = nombrePadecimiento(req.nombre());
        EnfermedadCronica enfermedad = enfermedadCronicaRepository.findFirstByEnfermedadcIgnoreCase(nombre)
                .orElseGet(() -> {
                    EnfermedadCronica nueva = new EnfermedadCronica();
                    nueva.setEnfermedadc(nombre);
                    nueva.setIdTipoEnfermedadc(tipoDe(req.tipo(), tipoEnfermedadcRepository::findFirstByTipoIgnoreCase,
                            () -> tipoEnfermedadcRepository.findAllByOrderByTipoAsc().stream()
                                    .map(TipoEnfermedadc::getTipo).toList(),
                            "enfermedad crónica"));
                    return enfermedadCronicaRepository.save(nueva);
                });
        EnfermedadcPacienteId id = new EnfermedadcPacienteId(enfermedad.getId(), paciente.getCurp());
        if (!enfermedadcPacienteRepository.existsById(id)) {
            enfermedadcPacienteRepository.save(new EnfermedadcPaciente(id, enfermedad, paciente));
        }
        return enfermedades(paciente);
    }

    /** Igual que {@link #quitarAlergia} para enfermedades crónicas. */
    @Transactional
    public List<CatalogoResponse> quitarEnfermedad(String curpPaciente, Integer idEnfermedadc) {
        Paciente paciente = buscarActivo(curpPaciente);
        enfermedadcPacienteRepository.findById(new EnfermedadcPacienteId(idEnfermedadc, paciente.getCurp()))
                .ifPresent(enfermedadcPacienteRepository::delete);
        return enfermedades(paciente);
    }

    private List<CatalogoResponse> alergias(Paciente paciente) {
        return respuesta(paciente).alergias();
    }

    private List<CatalogoResponse> enfermedades(Paciente paciente) {
        return respuesta(paciente).enfermedadesCronicas();
    }

    /** Sin espacios de sobra y con la primera letra en mayúscula ("  penicilina " → "Penicilina"). */
    static String nombrePadecimiento(String nombre) {
        String limpio = nombre.trim().replaceAll("\\s+", " ");
        return limpio.substring(0, 1).toUpperCase(Locale.ROOT) + limpio.substring(1);
    }

    /** El tipo indicado (debe existir) o "Otra" si no se manda. */
    private static <T> T tipoDe(String tipo, Function<String, java.util.Optional<T>> buscar,
                                java.util.function.Supplier<List<String>> existentes, String de) {
        String pedido = tipo == null || tipo.isBlank() ? TIPO_OTRA : tipo.trim();
        return buscar.apply(pedido).orElseThrow(() -> new RecursoNoEncontradoException(
                "No existe el tipo de " + de + " '" + pedido + "'; los tipos son " + existentes.get()));
    }

    /** Deja al paciente exactamente con estas alergias: solo borra las que sobran e inserta las nuevas. */
    private void reemplazarAlergias(Paciente paciente, Collection<Integer> ids) {
        Map<Integer, Alergia> catalogo = catalogo(ids, alergiaRepository::findAllById, Alergia::getId, "alergias");
        List<AlergiaPaciente> actuales = alergiaPacienteRepository.findById_Curp(paciente.getCurp());

        alergiaPacienteRepository.deleteAll(actuales.stream()
                .filter(a -> !catalogo.containsKey(a.getId().getIdAlergia()))
                .toList());
        Set<Integer> yaTiene = actuales.stream().map(a -> a.getId().getIdAlergia()).collect(Collectors.toSet());
        List<AlergiaPaciente> nuevas = new ArrayList<>();
        catalogo.forEach((id, alergia) -> {
            if (!yaTiene.contains(id)) {
                nuevas.add(new AlergiaPaciente(new AlergiaPacienteId(id, paciente.getCurp()), alergia, paciente));
            }
        });
        alergiaPacienteRepository.saveAll(nuevas);
    }

    private void reemplazarEnfermedades(Paciente paciente, Collection<Integer> ids) {
        Map<Integer, EnfermedadCronica> catalogo = catalogo(
                ids, enfermedadCronicaRepository::findAllById, EnfermedadCronica::getId, "enfermedades crónicas");
        List<EnfermedadcPaciente> actuales = enfermedadcPacienteRepository.findById_Curp(paciente.getCurp());

        enfermedadcPacienteRepository.deleteAll(actuales.stream()
                .filter(e -> !catalogo.containsKey(e.getId().getIdEnfermedadc()))
                .toList());
        Set<Integer> yaTiene = actuales.stream().map(e -> e.getId().getIdEnfermedadc()).collect(Collectors.toSet());
        List<EnfermedadcPaciente> nuevas = new ArrayList<>();
        catalogo.forEach((id, enfermedad) -> {
            if (!yaTiene.contains(id)) {
                nuevas.add(new EnfermedadcPaciente(new EnfermedadcPacienteId(id, paciente.getCurp()), enfermedad, paciente));
            }
        });
        enfermedadcPacienteRepository.saveAll(nuevas);
    }

    private static <T> Map<Integer, T> catalogo(Collection<Integer> ids,
                                                Function<Iterable<Integer>, List<T>> buscar,
                                                Function<T, Integer> id,
                                                String nombre) {
        Set<Integer> pedidos = new LinkedHashSet<>(ids);
        Map<Integer, T> encontrados = buscar.apply(pedidos).stream()
                .collect(Collectors.toMap(id, Function.identity()));
        List<Integer> faltantes = pedidos.stream().filter(i -> !encontrados.containsKey(i)).toList();
        if (!faltantes.isEmpty()) {
            throw new RecursoNoEncontradoException("No existen las " + nombre + " con id " + faltantes);
        }
        return encontrados;
    }

    // ---------- Utilidades ----------

    private PacienteResponse respuesta(Paciente paciente) {
        return PacienteMapper.toResponse(paciente,
                alergiaPacienteRepository.findById_Curp(paciente.getCurp()),
                enfermedadcPacienteRepository.findById_Curp(paciente.getCurp()));
    }

    private Paciente buscar(String curp) {
        String c = curp.trim().toUpperCase(Locale.ROOT);
        return pacienteRepository.findById(c)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el paciente con CURP " + c));
    }

    private Paciente buscarActivo(String curp) {
        Paciente paciente = buscar(curp);
        if (paciente.getFBaja() != null) {
            throw new RecursoNoEncontradoException("El paciente con CURP " + paciente.getCurp() + " está dado de baja");
        }
        return paciente;
    }

    private TipoSangre tipoSangre(String tipo) {
        return tipoSangreRepository.findByTipoIgnoreCase(tipo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el tipo de sangre " + tipo));
    }

    private static boolean esBajaVoluntaria(Paciente paciente) {
        return paciente.getIdMotivoBaja() != null
                && MOTIVO_BAJA_VOLUNTARIA.equalsIgnoreCase(paciente.getIdMotivoBaja().getMotivo());
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static boolean coincide(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
