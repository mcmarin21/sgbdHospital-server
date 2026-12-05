package com.gitlab.mcmarin21.sgbdhospital.presentation.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Fecha de nacimiento pasada y con una edad entre {@code edadMinima} y {@code edadMaxima} años (null se acepta; para
 * exigirla se usa @NotNull). Pacientes: 0 a 120 años. Empleados: 18 a 100 años. La BD tiene la misma regla
 * (CHK_paciente_f_nac, CHK_empleado_f_nac).
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = FechaNacimientoValidator.class)
public @interface FechaNacimiento {

    int edadMinima() default 0;

    int edadMaxima() default 120;

    String message() default "";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
