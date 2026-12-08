package com.gitlab.mcmarin21.sgbdhospital.presentation.validation;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FechaNacimientoValidatorTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 5);
    private static final Clock RELOJ = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    private final ConstraintValidatorContext ctx = mock(ConstraintValidatorContext.class, RETURNS_DEEP_STUBS);

    @Test
    void unPacienteDeHasta120AniosEsValido() {
        FechaNacimientoValidator v = validador(0, 120);

        assertThat(v.isValid(HOY.minusDays(1), ctx)).isTrue();
        assertThat(v.isValid(HOY.minusYears(120).plusDays(1), ctx)).isTrue();
        assertThat(v.isValid(null, ctx)).isTrue();
    }

    @Test
    void nacidoEn1800SeRechaza() {
        assertThat(validador(0, 120).isValid(LocalDate.of(1800, 1, 1), ctx)).isFalse();
        assertThat(validador(0, 120).isValid(HOY.minusYears(120), ctx)).isFalse();
        verify(ctx, org.mockito.Mockito.atLeastOnce()).buildConstraintViolationWithTemplate(anyString());
    }

    @Test
    void hoyOUnaFechaFuturaSeRechazan() {
        assertThat(validador(0, 120).isValid(HOY, ctx)).isFalse();
        assertThat(validador(0, 120).isValid(HOY.plusYears(1), ctx)).isFalse();
    }

    @Test
    void unEmpleadoDebeTenerEntre18Y100Anios() {
        FechaNacimientoValidator v = validador(18, 100);

        assertThat(v.isValid(HOY.minusYears(18), ctx)).isTrue();
        assertThat(v.isValid(HOY.minusYears(18).plusDays(1), ctx)).isFalse();
        assertThat(v.isValid(HOY.minusYears(100).plusDays(1), ctx)).isTrue();
        assertThat(v.isValid(HOY.minusYears(100), ctx)).isFalse();
    }

    private static FechaNacimientoValidator validador(int minima, int maxima) {
        FechaNacimientoValidator v = new FechaNacimientoValidator(RELOJ);
        FechaNacimiento anotacion = mock(FechaNacimiento.class);
        org.mockito.Mockito.when(anotacion.edadMinima()).thenReturn(minima);
        org.mockito.Mockito.when(anotacion.edadMaxima()).thenReturn(maxima);
        v.initialize(anotacion);
        return v;
    }
}
