package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.*;
import com.gitlab.mcmarin21.sgbdhospital.service.SolicitudService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Solicitudes que hacen los empleados en sesión (RF 1.2.8): cambios de datos sensibles (doctor y
 * recepcionista), vacaciones y emergencias (doctor), y la resolución de emergencias (recepción).
 */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class SolicitudController {

    private final SolicitudService solicitudService;

    @PostMapping(path = "/empleado/solicitud-cambio", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta solicitarCambio(Sesion sesion, @Valid @RequestBody SolicitudCambioRequest request) {
        solicitudService.solicitarCambio(sesion.idEmpleado(), request);
        return Respuesta.ok("Solicitud de cambio enviada");
    }

    @GetMapping("/empleado/solicitud-cambio")
    public List<SolicitudCambioResponse> misCambios(Sesion sesion) {
        return solicitudService.cambiosDe(sesion.idEmpleado());
    }

    @PostMapping(path = "/doctor/vacaciones", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta solicitarVacaciones(Sesion sesion, @Valid @RequestBody VacacionesRequest request) {
        solicitudService.solicitarVacaciones(sesion.idEmpleado(), request);
        return Respuesta.ok("Solicitud de vacaciones enviada");
    }

    @GetMapping("/doctor/vacaciones")
    public List<VacacionesResponse> misVacaciones(Sesion sesion) {
        return solicitudService.vacacionesDe(sesion.idEmpleado());
    }

    @PostMapping(path = "/doctor/emergencia", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta notificarEmergencia(Sesion sesion, @Valid @RequestBody EmergenciaRequest request) {
        solicitudService.notificarEmergencia(sesion.idEmpleado(), request.motivo());
        return Respuesta.ok("Emergencia notificada");
    }

    @GetMapping("/doctor/emergencia")
    public List<EmergenciaResponse> misEmergencias(Sesion sesion) {
        return solicitudService.emergenciasDe(sesion.idEmpleado());
    }

    @GetMapping("/emergencia")
    public List<EmergenciaResponse> emergencias(@RequestParam(defaultValue = "true") boolean soloPendientes) {
        return solicitudService.emergencias(soloPendientes);
    }

    @PostMapping(path = "/emergencia/{idSolicitud}/resolucion", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta resolverEmergencia(Sesion sesion, @PathVariable Integer idSolicitud,
                                                 @Valid @RequestBody ResolucionRequest request) {
        EmergenciaResponse resuelta =
                solicitudService.resolverEmergencia(idSolicitud, request.aprobar(), sesion.idEmpleado());
        return Respuesta.ok(request.aprobar() ? "Emergencia aprobada" : "Emergencia rechazada", resuelta);
    }
}
