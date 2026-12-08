package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VencimientoPagoService {

    private final LineaPagoRepository lineaPagoRepository;
    private final NotificacionService notificacionService;

    @Scheduled(fixedDelayString = "${hospital.pagos.revision-ms:60000}")
    @Transactional
    public void vencerPagosPendientes() {
        List<LineaPagoRepository.CitaVencida> canceladas = lineaPagoRepository.vencerLineasPago();
        if (canceladas.isEmpty()) {
            return;
        }
        canceladas.forEach(notificacionService::pagoVencido);
        log.info("Citas canceladas por falta de pago: {}", canceladas.size());
    }
}
