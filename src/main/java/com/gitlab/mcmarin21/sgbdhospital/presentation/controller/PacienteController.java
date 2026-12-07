package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import java.util.Map;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BajaPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaPacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResumenResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PadecimientoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.RegistroPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.AutenticacionService;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.PacienteService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(path = "/v1/paciente", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class PacienteController {

    private final PacienteAdminService pacienteAdminService;
    private final PacienteService pacienteService;
    private final AutenticacionService autenticacionService;

    /** RF 1.2.8.2: la recepción y la administración buscan pacientes por CURP o nombre. */
    @GetMapping
    public List<PacienteResumenResponse> buscar(@RequestParam(defaultValue = "") String busqueda) {
        return pacienteAdminService.buscar(busqueda);
    }

    @PostMapping(path = "", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta registrar(@Valid @RequestBody RegistroPacienteRequest request) {
        pacienteService.registrar(request);
        return Respuesta.ok("Paciente registrado");
    }

    @PostMapping(path = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta login(@Valid @RequestBody LoginPacienteRequest request) {
        String token = autenticacionService.loginPaciente(request).token();
        if (token.isEmpty()) {
            return Respuesta.fallo("Datos incorrectos", Map.of());
        }
        return Respuesta.ok("Sesión iniciada", Map.of("token", token));
    }

    @GetMapping("/{curp}")
    public PacienteResponse consultar(Sesion sesion, @PathVariable String curp) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.consultar(curp);
    }

    @PatchMapping(path = "/{curp}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta actualizar(Sesion sesion, @PathVariable String curp,
                                       @Valid @RequestBody ActualizacionPacienteRequest request) {
        sesion.exigirMismoPaciente(curp);
        pacienteService.actualizar(curp, request);
        return Respuesta.ok("Datos actualizados");
    }

    /** Agrega una alergia por nombre (si no está en el catálogo se agrega); devuelve las alergias del paciente. */
    @PostMapping(path = "/{curp}/alergia", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta agregarAlergia(Sesion sesion, @PathVariable String curp,
                                                 @Valid @RequestBody PadecimientoRequest request) {
        sesion.exigirMismoPaciente(curp);
        return Respuesta.ok("Alergia agregada", pacienteService.agregarAlergia(curp, request));
    }

    @DeleteMapping("/{curp}/alergia/{idAlergia}")
    public Respuesta quitarAlergia(Sesion sesion, @PathVariable String curp,
                                                @PathVariable Integer idAlergia) {
        sesion.exigirMismoPaciente(curp);
        pacienteService.quitarAlergia(curp, idAlergia);
        return Respuesta.ok("Alergia quitada");
    }

    /** Agrega una enfermedad crónica por nombre (si no está en el catálogo se agrega); devuelve las del paciente. */
    @PostMapping(path = "/{curp}/enfermedad-cronica", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta agregarEnfermedad(Sesion sesion, @PathVariable String curp,
                                                    @Valid @RequestBody PadecimientoRequest request) {
        sesion.exigirMismoPaciente(curp);
        return Respuesta.ok("Enfermedad crónica agregada", pacienteService.agregarEnfermedad(curp, request));
    }

    @DeleteMapping("/{curp}/enfermedad-cronica/{idEnfermedadc}")
    public Respuesta quitarEnfermedad(Sesion sesion, @PathVariable String curp,
                                                   @PathVariable Integer idEnfermedadc) {
        sesion.exigirMismoPaciente(curp);
        pacienteService.quitarEnfermedad(curp, idEnfermedadc);
        return Respuesta.ok("Enfermedad crónica quitada");
    }

    @GetMapping("/{curp}/cita")
    public List<CitaPacienteResponse> citas(Sesion sesion, @PathVariable String curp,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                            @RequestParam(required = false) String estado) {
        sesion.exigirMismoPaciente(curp);
        return pacienteService.citas(curp, desde, hasta, estado);
    }

    @PostMapping(path = "/{curp}/baja", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Respuesta darDeBaja(Sesion sesion, @PathVariable String curp,
                                      @Valid @RequestBody BajaPacienteRequest request) {
        sesion.exigirMismoPaciente(curp);
        pacienteService.darDeBaja(curp, request);
        return Respuesta.ok("Cuenta dada de baja");
    }
}
