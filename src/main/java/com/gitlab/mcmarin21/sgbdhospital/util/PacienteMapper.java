package com.gitlab.mcmarin21.sgbdhospital.util;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.AlergiaPaciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Direccion;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EnfermedadcPaciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CatalogoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.DireccionRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.ReglasPaciente;

import java.util.Comparator;
import java.util.List;

public final class PacienteMapper {

    private PacienteMapper() {
    }

    public static Direccion toDireccion(DireccionRequest req) {
        Direccion d = new Direccion();
        copiar(req, d);
        return d;
    }

    public static void copiar(DireccionRequest req, Direccion d) {
        d.setCodigoP(req.codigoP());
        d.setCalle(req.calle().trim());
        d.setNumExt(req.numExt().trim());
        d.setNumInt(req.numInt() == null || req.numInt().isBlank() ? null : req.numInt().trim());
        d.setLocalidad(req.localidad().trim());
        d.setMunicipio(req.municipio().trim());
        d.setEntidadFed(req.entidadFed().trim());
    }

    public static PacienteResponse toResponse(Paciente p,
                                              List<AlergiaPaciente> alergias,
                                              List<EnfermedadcPaciente> enfermedades) {
        Usuario u = p.getIdUsuario();
        Direccion d = p.getIdDireccion();
        return new PacienteResponse(
                p.getCurp(),
                u.getId(),
                u.getNombre(),
                u.getApePat(),
                u.getApeMat(),
                p.getCorreo(),
                p.getTelefono(),
                p.getFNac(),
                p.getTutor(),
                p.getIdTipoSangre().getTipo(),
                new PacienteResponse.DireccionResponse(
                        d.getCodigoP(), d.getCalle(), d.getNumExt(), d.getNumInt(),
                        d.getLocalidad(), d.getMunicipio(), d.getEntidadFed()),
                alergias.stream()
                        .map(a -> new CatalogoResponse(a.getIdAlergia().getId(), a.getIdAlergia().getAlergia(),
                                a.getIdAlergia().getIdTipoAlergia().getTipo()))
                        .sorted(Comparator.comparing(CatalogoResponse::nombre))
                        .toList(),
                enfermedades.stream()
                        .map(e -> new CatalogoResponse(e.getIdEnfermedadc().getId(), e.getIdEnfermedadc().getEnfermedadc(),
                                e.getIdEnfermedadc().getIdTipoEnfermedadc().getTipo()))
                        .sorted(Comparator.comparing(CatalogoResponse::nombre))
                        .toList(),
                p.getTutor() != null && ReglasPaciente.esMenorDeEdad(p),
                ReglasPaciente.tieneActualizacionPendiente(p),
                p.getFBaja(),
                p.getIdMotivoBaja() == null ? null : p.getIdMotivoBaja().getMotivo()
        );
    }
}
