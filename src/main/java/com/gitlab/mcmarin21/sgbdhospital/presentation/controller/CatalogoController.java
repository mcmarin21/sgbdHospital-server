package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.AlergiaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.ConsultorioRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EnfermedadCronicaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoAlergiaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoEnfermedadcRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoSangreRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CatalogoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ConsultorioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catálogos para los formularios de registro y edición del paciente. */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogoController {

    private final AlergiaRepository alergiaRepository;
    private final EnfermedadCronicaRepository enfermedadCronicaRepository;
    private final TipoSangreRepository tipoSangreRepository;
    private final TipoAlergiaRepository tipoAlergiaRepository;
    private final TipoEnfermedadcRepository tipoEnfermedadcRepository;
    private final ConsultorioRepository consultorioRepository;

    @GetMapping("/alergia")
    public List<CatalogoResponse> alergias() {
        return alergiaRepository.findAllByOrderByAlergiaAsc().stream()
                .map(a -> new CatalogoResponse(a.getId(), a.getAlergia(), a.getIdTipoAlergia().getTipo()))
                .toList();
    }

    @GetMapping("/enfermedad-cronica")
    public List<CatalogoResponse> enfermedadesCronicas() {
        return enfermedadCronicaRepository.findAllByOrderByEnfermedadcAsc().stream()
                .map(e -> new CatalogoResponse(e.getId(), e.getEnfermedadc(), e.getIdTipoEnfermedadc().getTipo()))
                .toList();
    }

    /** Tipos para agregar una alergia nueva (POST /v1/paciente/{curp}/alergia). */
    @GetMapping("/tipo-alergia")
    public List<CatalogoResponse> tiposAlergia() {
        return tipoAlergiaRepository.findAllByOrderByTipoAsc().stream()
                .map(t -> new CatalogoResponse(t.getId(), t.getTipo(), null))
                .toList();
    }

    /** Tipos para agregar una enfermedad crónica nueva (POST /v1/paciente/{curp}/enfermedad-cronica). */
    @GetMapping("/tipo-enfermedad-cronica")
    public List<CatalogoResponse> tiposEnfermedadCronica() {
        return tipoEnfermedadcRepository.findAllByOrderByTipoAsc().stream()
                .map(t -> new CatalogoResponse(t.getId(), t.getTipo(), null))
                .toList();
    }

    @GetMapping("/tipo-sangre")
    public List<CatalogoResponse> tiposSangre() {
        return tipoSangreRepository.findAll().stream()
                .map(t -> new CatalogoResponse(t.getId(), t.getTipo(), null))
                .toList();
    }

    /**
     * Consultorios por piso y número (cualquier empleado en sesión). Con turno, solo los que no ocupa un doctor
     * activo de ese turno (para dar de alta a un doctor).
     */
    @GetMapping("/consultorio")
    public List<ConsultorioResponse> consultorios(@RequestParam(required = false) Turno turno) {
        return (turno == null
                ? consultorioRepository.findAllByOrderByPisoAscNumeroAsc()
                : consultorioRepository.findLibresEnTurno(turno)).stream()
                .map(c -> new ConsultorioResponse(c.getId(), c.getPiso(), c.getNumero()))
                .toList();
    }
}
