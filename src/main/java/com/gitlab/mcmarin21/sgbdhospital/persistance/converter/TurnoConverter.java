package com.gitlab.mcmarin21.sgbdhospital.persistance.converter;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class TurnoConverter implements AttributeConverter<Turno, Character> {

    @Override
    public Character convertToDatabaseColumn(Turno turno) {
        return turno == null ? null : turno.codigo();
    }

    @Override
    public Turno convertToEntityAttribute(Character codigo) {
        return codigo == null ? null : Turno.deCodigo(codigo);
    }
}
