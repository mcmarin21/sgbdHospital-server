package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

/** Elemento de un catálogo (alergia, enfermedad crónica) con su tipo. */
public record CatalogoResponse(
        Integer id,
        String nombre,
        String tipo
) {
}
