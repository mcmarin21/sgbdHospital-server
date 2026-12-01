package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.util.Map;

public record ErrorResponse(int status, String mensaje, Map<String, String> errores) {
}
