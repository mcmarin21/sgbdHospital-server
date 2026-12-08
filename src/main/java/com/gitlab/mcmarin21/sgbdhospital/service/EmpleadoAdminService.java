package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Consultorio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Especialidad;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEmpleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoUsuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.ConsultorioRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EspecialidadRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.RecepcionistaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.UsuarioRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.AltaDoctorRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.AltaRecepcionistaRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaCanceladaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoAccionResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Administración de empleados (RF 1.2.8.3): alta de doctores y recepcionistas, baja y cambio de
 * turno. La baja y el cambio de turno de un doctor cancelan sus citas afectadas en la BD
 * (dbo.sp_baja_empleado, dbo.sp_cambiar_turno_empleado) y aquí se avisa a cada paciente.
 */
@Service
@RequiredArgsConstructor
public class EmpleadoAdminService {

    private final EmpleadoRepository empleadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final DoctorRepository doctorRepository;
    private final RecepcionistaRepository recepcionistaRepository;
    private final EspecialidadRepository especialidadRepository;
    private final ConsultorioRepository consultorioRepository;
    private final PacienteRepository pacienteRepository;
    private final NotificacionService notificacionService;

    @Transactional
    public EmpleadoResponse altaDoctor(AltaDoctorRequest req) {
        String curp = curp(req.curp());
        String cedula = req.cedulaProfesional().trim();
        exigirCurpLibre(curp);
        if (doctorRepository.existsById(cedula)) {
            throw new RecursoDuplicadoException("Ya existe un doctor con la cédula " + cedula);
        }
        Especialidad especialidad = especialidadRepository.findById(req.idEspecialidad())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la especialidad " + req.idEspecialidad()));
        Consultorio consultorio = consultorioRepository.findById(req.idConsultorio())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el consultorio " + req.idConsultorio()));
        exigirConsultorioLibre(consultorio.getId(), req.turno(), 0);

        Empleado empleado = nuevoEmpleado(req.nombre(), req.apePat(), req.apeMat(), curp, req.fNac(),
                req.contrasena(), TipoEmpleado.DOCTOR);
        Doctor doctor = new Doctor();
        doctor.setCedulaProfesional(cedula);
        doctor.setIdEmpleado(empleado);
        doctor.setIdEspecialidad(especialidad);
        doctor.setIdConsultorio(consultorio);
        doctorRepository.saveAndFlush(doctor);

        return asignarTurno(empleado, req.turno());
    }

    @Transactional
    public EmpleadoResponse altaRecepcionista(AltaRecepcionistaRequest req) {
        String curp = curp(req.curp());
        exigirCurpLibre(curp);
        exigirVentanillaLibre(req.ventanilla(), req.turno(), 0);

        Empleado empleado = nuevoEmpleado(req.nombre(), req.apePat(), req.apeMat(), curp, req.fNac(),
                req.contrasena(), TipoEmpleado.RECEPCIONISTA);
        Recepcionista recepcionista = new Recepcionista();
        recepcionista.setIdEmpleado(empleado);
        recepcionista.setVentanilla(req.ventanilla());
        recepcionistaRepository.saveAndFlush(recepcionista);

        return asignarTurno(empleado, req.turno());
    }

    /** perfil: Doctor, Recepcionista o Administrador (vacío = todos). */
    @Transactional(readOnly = true)
    public List<EmpleadoResponse> listar(String perfil, boolean soloActivos) {
        return empleadoRepository.listar(perfil == null ? "" : perfil.trim(), soloActivos).stream()
                .map(EmpleadoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmpleadoResponse consultar(Integer idEmpleado) {
        return EmpleadoResponse.de(empleadoRepository.vista(idEmpleado)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el empleado " + idEmpleado)));
    }

    @Transactional
    public EmpleadoAccionResponse darDeBaja(Integer idEmpleado, Integer idAdministrador) {
        if (idEmpleado.equals(idAdministrador)) {
            throw new OperacionNoPermitidaException("No puedes darte de baja a ti mismo");
        }
        activo(idEmpleado);
        List<CitaRepository.CitaCanceladaDoctor> canceladas = empleadoRepository.darDeBaja(idEmpleado);
        return resultado(idEmpleado, canceladas);
    }

    @Transactional
    public EmpleadoAccionResponse cambiarTurno(Integer idEmpleado, Turno turno) {
        Empleado empleado = activo(idEmpleado);
        String actual = empleadoRepository.turnoDe(idEmpleado);
        if (String.valueOf(turno.codigo()).equals(actual)) {
            throw new OperacionNoPermitidaException("El empleado ya está en el turno " + nombre(turno));
        }
        if (empleado.getTipoEmpleado() == TipoEmpleado.DOCTOR) {
            doctorRepository.findByIdEmpleado_Id(idEmpleado)
                    .ifPresent(d -> exigirConsultorioLibre(d.getIdConsultorio().getId(), turno, idEmpleado));
        } else if (empleado.getTipoEmpleado() == TipoEmpleado.RECEPCIONISTA) {
            recepcionistaRepository.findByIdEmpleado_Id(idEmpleado)
                    .ifPresent(r -> exigirVentanillaLibre(r.getVentanilla(), turno, idEmpleado));
        }
        List<CitaRepository.CitaCanceladaDoctor> canceladas =
                empleadoRepository.cambiarTurno(idEmpleado, String.valueOf(turno.codigo()));
        return resultado(idEmpleado, canceladas);
    }

    // ---------- Reglas compartidas con las solicitudes de cambio de datos ----------

    /** Para altas y cambios de CURP: ni otro empleado activo ni un paciente (un paciente no puede ser empleado). */
    void exigirCurpLibre(String curp) {
        if (empleadoRepository.existsByCurpEmplIgnoreCaseAndActivoTrue(curp)) {
            throw new RecursoDuplicadoException("Ya hay un empleado activo con la CURP " + curp);
        }
        if (pacienteRepository.esPacienteActivo(curp)) {
            throw new OperacionNoPermitidaException("La CURP " + curp
                    + " es de un paciente registrado; un paciente no puede ser empleado");
        }
    }

    void exigirConsultorioLibre(Integer idConsultorio, Turno turno, Integer idEmpleadoExcluido) {
        if (Boolean.TRUE.equals(doctorRepository.consultorioOcupado(
                idConsultorio, String.valueOf(turno.codigo()), idEmpleadoExcluido))) {
            throw new OperacionNoPermitidaException(
                    "El consultorio ya lo ocupa otro doctor del turno " + nombre(turno));
        }
    }

    void exigirVentanillaLibre(Integer ventanilla, Turno turno, Integer idEmpleadoExcluido) {
        if (Boolean.TRUE.equals(recepcionistaRepository.ventanillaOcupada(
                ventanilla, String.valueOf(turno.codigo()), idEmpleadoExcluido))) {
            throw new OperacionNoPermitidaException(
                    "La ventanilla " + ventanilla + " ya la tiene otra recepcionista del turno " + nombre(turno));
        }
    }

    Turno turnoDe(Integer idEmpleado) {
        String codigo = empleadoRepository.turnoDe(idEmpleado);
        return codigo == null ? null : Turno.deCodigo(codigo.charAt(0));
    }

    static String curp(String curp) {
        return curp.trim().toUpperCase(Locale.ROOT);
    }

    // ---------- Auxiliares ----------

    private Empleado activo(Integer idEmpleado) {
        Empleado empleado = empleadoRepository.findById(idEmpleado)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el empleado " + idEmpleado));
        if (!Boolean.TRUE.equals(empleado.getActivo())) {
            throw new OperacionNoPermitidaException("El empleado " + idEmpleado + " ya está dado de baja");
        }
        return empleado;
    }

    private Empleado nuevoEmpleado(String nombre, String apePat, String apeMat, String curp, LocalDate fNac,
                                   String contrasena, TipoEmpleado tipo) {
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre.trim());
        usuario.setApePat(apePat.trim());
        usuario.setApeMat(apeMat.trim());
        usuario.setContrasena(contrasena);
        usuario.setTipoUsuario(TipoUsuario.EMPLEADO);
        usuario = usuarioRepository.save(usuario);

        Empleado empleado = new Empleado();
        empleado.setIdUsuario(usuario);
        empleado.setCurpEmpl(curp);
        empleado.setFNac(fNac);
        empleado.setFContratacion(LocalDate.now());
        empleado.setActivo(true);
        empleado.setTipoEmpleado(tipo);
        return empleadoRepository.saveAndFlush(empleado);
    }

    /** El horario (lunes a viernes del turno) lo crea dbo.sp_cambiar_turno_empleado. */
    private EmpleadoResponse asignarTurno(Empleado empleado, Turno turno) {
        empleadoRepository.cambiarTurno(empleado.getId(), String.valueOf(turno.codigo()));
        return consultar(empleado.getId());
    }

    private EmpleadoAccionResponse resultado(Integer idEmpleado, List<CitaRepository.CitaCanceladaDoctor> canceladas) {
        canceladas.forEach(notificacionService::canceladaPorDoctor);
        return new EmpleadoAccionResponse(consultar(idEmpleado),
                canceladas.stream().map(CitaCanceladaResponse::de).toList());
    }

    static String nombre(Turno turno) {
        return turno == Turno.MATUTINO ? "matutino" : "vespertino";
    }
}
