package com.gitlab.mcmarin21.sgbdhospital.persistance.converter;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoUsuario;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class TipoUsuarioConverter implements AttributeConverter<TipoUsuario, Integer> {

    @Override
    public Integer convertToDatabaseColumn(TipoUsuario tipo) {
        return tipo == null ? null : tipo.codigo();
    }

    @Override
    public TipoUsuario convertToEntityAttribute(Integer codigo) {
        return codigo == null ? null : TipoUsuario.deCodigo(codigo);
    }
}
