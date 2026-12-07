package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import java.util.Map;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.*;
import com.gitlab.mcmarin21.sgbdhospital.service.EmpleadoAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.SolicitudService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Operaciones de la administración (RF 1.2.8.3); solo perfil ADMINISTRADOR (ver SeguridadConfig). */
@RestController
@RequestMapping(path = "/v1/admin", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class AdminController {

    private final EmpleadoAdminService empleadoAdminService;
    private final SolicitudService solicitudService;
    private final PacienteAdminService pacienteAdminService;

    // ---------- Empleados ----------

    @PostMapping(path = "/doctor", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta altaDoctor(@Valid @RequestBody AltaDoctorRequest request) {
        return Respuesta.ok("Doctor dado de alta", Map.of("numeroEmpleado", empleadoAdminService.altaDoctor(request).numeroEmpleado()));
    }

    @PostMapping(path = "/recepcionista", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta altaRecepcionista(@Valid @RequestBody AltaRecepcionistaRequest request) {
        return Respuesta.ok("Recepcionista dado de alta", Map.of("numeroEmpleado", empleadoAdminService.altaRecepcionista(request).numeroEmpleado()));
    }

    /** perfil: Doctor, Recepcionista o Administrador; sin perfil, todos. */
    @GetMapping("/empleado")
    public List<EmpleadoResponse> empleados(@RequestParam(required = false) String perfil,
                                            @RequestParam(defaultValue = "false") boolean soloActivos) {
        return empleadoAdminService.listar(perfil, soloActivos);
    }

    @GetMapping("/empleado/{numeroEmpleado}")
    public EmpleadoResponse empleado(@PathVariable Integer numeroEmpleado) {
        return empleadoAdminService.consultar(numeroEmpleado);
    }

    @PostMapping("/empleado/{numeroEmpleado}/baja")
    public Respuesta bajaEmpleado(Sesion sesion, @PathVariable Integer numeroEmpleado) {
        empleadoAdminService.darDeBaja(numeroEmpleado, sesion.idEmpleado());
        return Respuesta.ok("Empleado dado de baja");
    }

    @PutMapping(path = "/empleado/{numeroEmpleado}/turno", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta cambiarTurno(@PathVariable Integer numeroEmpleado,
                                               @Valid @RequestBody CambioTurnoRequest request) {
        empleadoAdminService.cambiarTurno(numeroEmpleado, request.turno());
        return Respuesta.ok("Turno actualizado");
    }

    // ---------- Solicitudes de los empleados ----------

    @GetMapping("/solicitud-cambio")
    public List<SolicitudCambioResponse> solicitudesCambio(@RequestParam(defaultValue = "true") boolean soloPendientes) {
        return solicitudService.cambios(soloPendientes);
    }

    @PostMapping(path = "/solicitud-cambio/{idSolicitud}/resolucion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta resolverCambio(Sesion sesion, @PathVariable Integer idSolicitud,
                                                  @Valid @RequestBody ResolucionRequest request) {
        solicitudService.resolverCambio(idSolicitud, request.aprobar(), sesion.idEmpleado());
        return Respuesta.ok(request.aprobar() ? "Solicitud aprobada" : "Solicitud rechazada");
    }

    @GetMapping("/vacaciones")
    public List<VacacionesResponse> vacaciones(@RequestParam(defaultValue = "true") boolean soloPendientes) {
        return solicitudService.vacaciones(soloPendientes);
    }

    @PostMapping(path = "/vacaciones/{idSolicitud}/resolucion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta resolverVacaciones(@PathVariable Integer idSolicitud,
                                                 @Valid @RequestBody ResolucionRequest request) {
        solicitudService.resolverVacaciones(idSolicitud, request.aprobar());
        return Respuesta.ok(request.aprobar() ? "Vacaciones aprobadas" : "Vacaciones rechazadas");
    }

    // ---------- Pacientes ----------

    @PatchMapping(path = "/paciente/{curp}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta corregirPaciente(@PathVariable String curp,
                                             @Valid @RequestBody CorreccionPacienteRequest request) {
        pacienteAdminService.corregir(curp, request);
        return Respuesta.ok("Datos del paciente corregidos");
    }

    @PostMapping(path = "/paciente/{curp}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta bajaPaciente(@PathVariable String curp,
                                         @Valid @RequestBody BajaAdministrativaRequest request) {
        pacienteAdminService.darDeBaja(curp, request.idMotivoBaja());
        return Respuesta.ok("Paciente dado de baja");
    }
}
