package com.gitlab.mcmarin21.sgbdhospital.persistance.entity.converters;

import com.gitlab.mcmarin21.sgbdhospital.persistance.enums.EstadoSolDiasIn;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.stream.Stream;

@Converter(autoApply = true)
public class EstadoSolDiasInConverter implements AttributeConverter<EstadoSolDiasIn, Character> {

    @Override
    public Character convertToDatabaseColumn(EstadoSolDiasIn attribute) {
        if(attribute == null)
            return null;
        return attribute.getCode();
    }

    @Override
    public EstadoSolDiasIn convertToEntityAttribute(Character dbData) {
        if(dbData == null)
            return null;
        return Stream.of(EstadoSolDiasIn.values())
                .filter(c -> c.getCode().equals(dbData))
                .findFirst()
                .orElseThrow(IllegalArgumentException::new);
    }
}
