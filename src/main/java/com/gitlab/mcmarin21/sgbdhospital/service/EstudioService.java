package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Estudio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstudioRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.UsuarioRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EstudioResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Estudios (reglas 1.1.6.4 y RF 1.2.5.4). Se cobran en caja (CajaService); aquí un doctor registra que los realizó y
 * desde cuándo se recogen, la recepción los entrega una sola vez dentro de 7 días hábiles, y los no recogidos se
 * marcan como destruidos.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EstudioService {

    static final int DIAS_HABILES_PARA_RECOGER = 7;

    static final char POR_REALIZAR = 'P';
    static final char LISTO = 'R';
    static final char ENTREGADO = 'E';
    static final char DESTRUIDO = 'D';

    private final EstudioRepository estudioRepository;
    private final DoctorRepository doctorRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;

    /** estado: P, R, E o D; sin estado, los que siguen abiertos (por realizar y listos para recoger). */
    @Transactional(readOnly = true)
    public List<EstudioResponse> buscar(Character estado, String curp) {
        List<String> estados = estado == null
                ? List.of(String.valueOf(POR_REALIZAR), String.valueOf(LISTO))
                : List.of(String.valueOf(estado));
        String c = curp == null ? "" : curp.trim().toUpperCase();
        return estudioRepository.buscar(estados, c).stream().map(EstudioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<EstudioResponse> delPaciente(String curp) {
        String c = curp.trim().toUpperCase();
        // Por CURP: también personas sin registro (vacunas y estudios no exigen ser paciente)
        return estudioRepository.delPaciente(c).stream().map(EstudioResponse::de).toList();
    }

    /** Solo un doctor registra la realización (RF 1.2.5.4); se avisa al paciente desde cuándo puede recogerlo. */
    @Transactional
    public EstudioResponse registrarRealizacion(Integer idEstudio, LocalDate fDisponible, Sesion sesion) {
        Estudio e = estudio(idEstudio);
        if (e.getEstado() != POR_REALIZAR) {
            throw new OperacionNoPermitidaException("El estudio " + idEstudio + " ya se realizó");
        }
        if (fDisponible.isBefore(LocalDate.now())) {
            throw new OperacionNoPermitidaException("La fecha para recoger los resultados no puede ser anterior a hoy");
        }
        Doctor doctor = sesion.cedulaProfesional() == null ? null
                : doctorRepository.findById(sesion.cedulaProfesional()).orElse(null);
        if (doctor == null) {
            throw new OperacionNoPermitidaException("Solo un doctor registra la realización de estudios");
        }
        // Antes de tocar el estudio: la consulta nativa guarda los cambios pendientes, y un estudio en 'R' sin
        // fecha límite viola CHK_estudio_datos.
        LocalDate fLimite = estudioRepository.sumarDiasHabiles(fDisponible, DIAS_HABILES_PARA_RECOGER);
        e.setCedulaProfesional(doctor);
        e.setEstado(LISTO);
        e.setFRealizacion(LocalDateTime.now());
        e.setFDisponible(fDisponible);
        e.setFLimite(fLimite);
        estudioRepository.saveAndFlush(e);
        notificacionService.estudioListo(e);
        return vista(idEstudio);
    }

    /**
     * La recepción entrega los resultados una sola vez, entre la fecha notificada y la fecha límite. Si el plazo ya
     * venció, el estudio queda destruido (ese cambio se guarda aunque la entrega se rechace).
     */
    @Transactional(noRollbackFor = OperacionNoPermitidaException.class)
    public EstudioResponse entregar(Integer idEstudio, Integer idUsuario) {
        Estudio e = estudio(idEstudio);
        switch (e.getEstado()) {
            case POR_REALIZAR -> throw new OperacionNoPermitidaException("El estudio " + idEstudio
                    + " todavía no se realiza");
            case ENTREGADO -> throw new OperacionNoPermitidaException("Los resultados del estudio " + idEstudio
                    + " ya se entregaron; solo se entregan una vez");
            case DESTRUIDO -> throw new OperacionNoPermitidaException("Los resultados del estudio " + idEstudio
                    + " se destruyeron porque no se recogieron a tiempo");
            default -> { }
        }
        LocalDate hoy = LocalDate.now();
        if (hoy.isBefore(e.getFDisponible())) {
            throw new OperacionNoPermitidaException("Los resultados se pueden recoger a partir del " + e.getFDisponible());
        }
        if (hoy.isAfter(e.getFLimite())) {
            e.setEstado(DESTRUIDO);
            e.setFDestruccion(LocalDateTime.now());
            estudioRepository.saveAndFlush(e);
            throw new OperacionNoPermitidaException("El plazo para recoger los resultados venció el " + e.getFLimite()
                    + "; el estudio se marca como destruido");
        }
        e.setEstado(ENTREGADO);
        e.setFEntrega(LocalDateTime.now());
        e.setIdUsuarioEntrega(usuarioRepository.getReferenceById(idUsuario));
        estudioRepository.saveAndFlush(e);
        return vista(idEstudio);
    }

    /** Marca como destruidos los estudios que no se recogieron en su plazo (al arrancar y cada hora). */
    @Scheduled(fixedDelayString = "${hospital.estudios.revision-ms:3600000}")
    @Transactional
    public void destruirVencidos() {
        Integer destruidos = estudioRepository.destruirVencidos();
        if (destruidos != null && destruidos > 0) {
            log.info("Estudios destruidos por no recogerse a tiempo: {}", destruidos);
        }
    }

    private Estudio estudio(Integer idEstudio) {
        return estudioRepository.findById(idEstudio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el estudio " + idEstudio));
    }

    private EstudioResponse vista(Integer idEstudio) {
        return estudioRepository.vista(idEstudio).map(EstudioResponse::de)
                .orElseThrow(() -> new IllegalStateException("No se encontró el estudio " + idEstudio));
    }
}
