package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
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
    private final MotivoBajaRepository motivoBajaRepository;
    private final CitaRepository citaRepository;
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

        Paciente paciente = pacienteRepository.findById(curp).orElse(null);
        if (paciente != null && paciente.getFBaja() == null) {
            throw new RecursoDuplicadoException("Ya existe un paciente con la CURP " + curp);
        }
        if (paciente != null && !esBajaVoluntaria(paciente)) {
            throw new OperacionNoPermitidaException(
                    "El paciente con CURP " + curp + " fue dado de baja por la administración y no puede volver a registrarse");
        }
        if (pacienteRepository.existsByCorreoIgnoreCaseAndCurpNot(correo, curp)) {
            throw new RecursoDuplicadoException("Ya existe un paciente con el correo " + correo);
        }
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

        reemplazarAlergias(paciente, req.alergias() == null ? List.of() : req.alergias());
        reemplazarEnfermedades(paciente, req.enfermedadesCronicas() == null ? List.of() : req.enfermedadesCronicas());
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
            String correo = req.correo().trim().toLowerCase(Locale.ROOT);
            if (pacienteRepository.existsByCorreoIgnoreCaseAndCurpNot(correo, curp)) {
                throw new RecursoDuplicadoException("Ya existe un paciente con el correo " + correo);
            }
            paciente.setCorreo(correo);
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

    // ---------- Alergias y enfermedades crónicas ----------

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
