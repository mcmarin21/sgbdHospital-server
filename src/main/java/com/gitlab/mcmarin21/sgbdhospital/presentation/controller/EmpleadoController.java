package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import java.util.Map;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginEmpleadoRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.AutenticacionService;
import com.gitlab.mcmarin21.sgbdhospital.service.EmpleadoAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class EmpleadoController {

    private final AutenticacionService autenticacionService;
    private final EmpleadoAdminService empleadoAdminService;

    @PostMapping(path = "/empleado/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta login(@Valid @RequestBody LoginEmpleadoRequest request) {
        return Respuesta.ok("Sesión iniciada", Map.of("token", autenticacionService.loginEmpleado(request).token()));
    }

    /** Quién es el dueño del token (para que el frontend sepa qué pantallas mostrar). */
    @GetMapping("/sesion")
    public Sesion sesion(Sesion sesion) {
        return sesion;
    }

    /** Datos del empleado en sesión, para "Mi cuenta" (perfil, turno, consultorio o ventanilla). */
    @GetMapping("/empleado/yo")
    public EmpleadoResponse yo(Sesion sesion) {
        return empleadoAdminService.consultar(sesion.idEmpleado());
    }
}
