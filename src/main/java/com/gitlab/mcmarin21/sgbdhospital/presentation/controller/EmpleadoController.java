package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginEmpleadoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SesionResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.AutenticacionService;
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

    @PostMapping(path = "/empleado/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SesionResponse login(@Valid @RequestBody LoginEmpleadoRequest request) {
        return autenticacionService.loginEmpleado(request);
    }

    /** Quién es el dueño del token (para que el frontend sepa qué pantallas mostrar). */
    @GetMapping("/sesion")
    public Sesion sesion(Sesion sesion) {
        return sesion;
    }
}
