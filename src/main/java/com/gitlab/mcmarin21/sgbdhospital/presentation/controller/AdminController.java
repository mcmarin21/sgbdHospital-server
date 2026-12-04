package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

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
    public EmpleadoResponse altaDoctor(@Valid @RequestBody AltaDoctorRequest request) {
        return empleadoAdminService.altaDoctor(request);
    }

    @PostMapping(path = "/recepcionista", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EmpleadoResponse altaRecepcionista(@Valid @RequestBody AltaRecepcionistaRequest request) {
        return empleadoAdminService.altaRecepcionista(request);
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
    public EmpleadoAccionResponse bajaEmpleado(Sesion sesion, @PathVariable Integer numeroEmpleado) {
        return empleadoAdminService.darDeBaja(numeroEmpleado, sesion.idEmpleado());
    }

    @PutMapping(path = "/empleado/{numeroEmpleado}/turno", consumes = MediaType.APPLICATION_JSON_VALUE)
    public EmpleadoAccionResponse cambiarTurno(@PathVariable Integer numeroEmpleado,
                                               @Valid @RequestBody CambioTurnoRequest request) {
        return empleadoAdminService.cambiarTurno(numeroEmpleado, request.turno());
    }

    // ---------- Solicitudes de los empleados ----------

    @GetMapping("/solicitud-cambio")
    public List<SolicitudCambioResponse> solicitudesCambio(@RequestParam(defaultValue = "true") boolean soloPendientes) {
        return solicitudService.cambios(soloPendientes);
    }

    @PostMapping(path = "/solicitud-cambio/{idSolicitud}/resolucion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SolicitudCambioResponse resolverCambio(Sesion sesion, @PathVariable Integer idSolicitud,
                                                  @Valid @RequestBody ResolucionRequest request) {
        return solicitudService.resolverCambio(idSolicitud, request.aprobar(), sesion.idEmpleado());
    }

    @GetMapping("/vacaciones")
    public List<VacacionesResponse> vacaciones(@RequestParam(defaultValue = "true") boolean soloPendientes) {
        return solicitudService.vacaciones(soloPendientes);
    }

    @PostMapping(path = "/vacaciones/{idSolicitud}/resolucion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public VacacionesResponse resolverVacaciones(@PathVariable Integer idSolicitud,
                                                 @Valid @RequestBody ResolucionRequest request) {
        return solicitudService.resolverVacaciones(idSolicitud, request.aprobar());
    }

    // ---------- Pacientes ----------

    @PatchMapping(path = "/paciente/{curp}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse corregirPaciente(@PathVariable String curp,
                                             @Valid @RequestBody CorreccionPacienteRequest request) {
        return pacienteAdminService.corregir(curp, request);
    }

    @PostMapping(path = "/paciente/{curp}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    public PacienteResponse bajaPaciente(@PathVariable String curp,
                                         @Valid @RequestBody BajaAdministrativaRequest request) {
        return pacienteAdminService.darDeBaja(curp, request.idMotivoBaja());
    }
}
