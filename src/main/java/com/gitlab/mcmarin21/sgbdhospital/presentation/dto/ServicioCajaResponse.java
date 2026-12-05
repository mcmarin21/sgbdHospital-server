package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;

public record ServicioCajaResponse(Integer idServicio, String nombre, String tipo, BigDecimal precio) {
}
