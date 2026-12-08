package com.gitlab.mcmarin21.sgbdhospital.presentation.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Clock;
import java.time.LocalDate;

public class FechaNacimientoValidator implements ConstraintValidator<FechaNacimiento, LocalDate> {

    private final Clock clock;
    private int edadMinima;
    private int edadMaxima;

    public FechaNacimientoValidator() {
        this(Clock.systemDefaultZone());
    }

    FechaNacimientoValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void initialize(FechaNacimiento anotacion) {
        edadMinima = anotacion.edadMinima();
        edadMaxima = anotacion.edadMaxima();
    }

    @Override
    public boolean isValid(LocalDate fNac, ConstraintValidatorContext ctx) {
        if (fNac == null) {
            return true;
        }
        LocalDate hoy = LocalDate.now(clock);
        String error = null;
        if (!fNac.isBefore(hoy)) {
            error = "debe ser una fecha pasada";
        } else if (!fNac.isAfter(hoy.minusYears(edadMaxima))) {
            error = "no puede ser de hace " + edadMaxima + " años o más";
        } else if (fNac.isAfter(hoy.minusYears(edadMinima))) {
            error = "debe ser de una persona de al menos " + edadMinima + " años";
        }
        if (error == null) {
            return true;
        }
        ctx.disableDefaultConstraintViolation();
        ctx.buildConstraintViolationWithTemplate(error).addConstraintViolation();
        return false;
    }
}
