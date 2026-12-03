package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.BitacoraEstatusCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.BitacoraHistorialCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.BitacoraEstatusCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.BitacoraHistorialCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.HistorialMedicoRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BitacoraEstatusCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.BitacoraHistorialCitaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Consulta de las bitácoras (RF 1.2.9 y 1.2.10). Nadie puede modificarlas: no hay más operaciones. */
@Service
@RequiredArgsConstructor
public class BitacoraService {

    private static final LocalDate SIN_LIMITE_INFERIOR = LocalDate.of(1900, 1, 1);
    private static final LocalDate SIN_LIMITE_SUPERIOR = LocalDate.of(9999, 12, 30);

    private final BitacoraEstatusCitaRepository estatusRepository;
    private final BitacoraHistorialCitaRepository historialRepository;
    private final HistorialMedicoRepository historialMedicoRepository;

    /** Solo el administrador (lo restringe SeguridadConfig). desde/hasta son de la fecha del movimiento. */
    @Transactional(readOnly = true)
    public List<BitacoraEstatusCitaResponse> estatusCita(Integer idCita, String estatus, LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return estatusRepository.buscar(
                        idCita == null ? 0 : idCita,
                        estatus == null ? "" : estatus.trim(),
                        Timestamp.valueOf((desde == null ? SIN_LIMITE_INFERIOR : desde).atStartOfDay()),
                        Timestamp.valueOf((hasta == null ? SIN_LIMITE_SUPERIOR : hasta).plusDays(1).atStartOfDay()))
                .stream()
                .map(BitacoraService::toResponse)
                .toList();
    }

    /**
     * El administrador ve todo; el doctor solo los movimientos de los pacientes que atiende o
     * atendió (RF 1.2.10). desde/hasta son de la fecha de la cita.
     */
    @Transactional(readOnly = true)
    public List<BitacoraHistorialCitaResponse> historialCitas(Sesion sesion, String curp, String cedula,
                                                              LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        String curpFiltro = curp == null ? "" : curp.trim().toUpperCase(Locale.ROOT);
        String doctorConsulta = "";
        if (sesion.es(Perfil.DOCTOR)) {
            doctorConsulta = sesion.cedulaProfesional();
            if (!curpFiltro.isEmpty()
                    && !Boolean.TRUE.equals(historialMedicoRepository.doctorAtiendePaciente(doctorConsulta, curpFiltro))) {
                throw new AccesoDenegadoException("Solo puedes consultar el historial de citas de tus pacientes");
            }
        }
        return historialRepository.buscar(
                        curpFiltro,
                        cedula == null ? "" : cedula.trim(),
                        desde == null ? SIN_LIMITE_INFERIOR : desde,
                        hasta == null ? SIN_LIMITE_SUPERIOR : hasta,
                        doctorConsulta)
                .stream()
                .map(BitacoraService::toResponse)
                .toList();
    }

    private static void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new OperacionNoPermitidaException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
    }

    private static BitacoraEstatusCitaResponse toResponse(BitacoraEstatusCita b) {
        return new BitacoraEstatusCitaResponse(b.getId(), b.getIdCita(), b.getFMovimiento().toLocalDateTime(),
                b.getEstatus(), b.getEstatusAnterior(), b.getFechaCita().toLocalDateTime(), b.getEspecialidad(),
                b.getCosto(), b.getPoliticaCancelacion(), b.getMontoDevuelto(), b.getIdUsuario(), b.getRealizadoPor());
    }

    private static BitacoraHistorialCitaResponse toResponse(BitacoraHistorialCita b) {
        return new BitacoraHistorialCitaResponse(b.getId(), b.getIdHistorial(), b.getIdCita(),
                b.getFMovimiento().toLocalDateTime(), b.getFechaCita(), b.getHoraCita(), b.getCurp(),
                b.getNombrePaciente(), b.getIdReceta(), b.getCedulaProfesional(), b.getNombreDoctor(),
                b.getEstatus(), b.getEspecialidad(), b.getPiso(), b.getConsultorio(), b.getIdUsuario(),
                b.getRealizadoPor());
    }
}
