package com.gitlab.mcmarin21.sgbdhospital.util;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Direccion;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.DireccionRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;

public final class PacienteMapper {

    private PacienteMapper() {
    }

    public static Direccion toDireccion(DireccionRequest req) {
        Direccion d = new Direccion();
        d.setCodigoP(req.codigoP());
        d.setCalle(req.calle().trim());
        d.setNumExt(req.numExt().trim());
        d.setNumInt(req.numInt() == null || req.numInt().isBlank() ? null : req.numInt().trim());
        d.setLocalidad(req.localidad().trim());
        d.setMunicipio(req.municipio().trim());
        d.setEntidadFed(req.entidadFed().trim());
        return d;
    }

    public static PacienteResponse toResponse(Paciente p) {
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
                        d.getLocalidad(), d.getMunicipio(), d.getEntidadFed())
        );
    }
}
