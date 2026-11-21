package com.aerialt.sparks.security;

import com.aerialt.sparks.security.dto.UsuarioResponse;
import org.mapstruct.Mapper;

@Mapper
public interface UsuarioMapper {

    UsuarioResponse aResponse(Usuario usuario);
}
