package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VencimientoPagoService {

    private final LineaPagoRepository lineaPagoRepository;

    @Scheduled(fixedDelayString = "${hospital.pagos.revision-ms:60000}")
    @Transactional
    public void vencerPagosPendientes() {
        Integer canceladas = lineaPagoRepository.vencerLineasPago();
        if (canceladas != null && canceladas > 0) {
            log.info("Citas canceladas por falta de pago: {}", canceladas);
        }
    }
}
