package com.gitlab.mcmarin21.sgbdhospital.persistance.converter;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEmpleado;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class TipoEmpleadoConverter implements AttributeConverter<TipoEmpleado, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TipoEmpleado tipo) {
        return tipo == null ? null : tipo.codigo();
    }

    @Override
    public TipoEmpleado convertToEntityAttribute(Integer codigo) {
        return codigo == null ? null : TipoEmpleado.deCodigo(codigo);
    }
}
