package mx.codemx.modules.retos.mapper;

import mx.codemx.modules.retos.Reto;
import mx.codemx.modules.retos.domain.RetoDominio;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RetoMapper {

    @Mapping(source = "creadoEn", target = "fechaCreacion")
    @Mapping(target = "editable", ignore = true)
    RetoDominio toDominio(Reto entidad);

    @Mapping(source = "fechaCreacion", target = "creadoEn",
            defaultExpression = "java(java.time.Instant.now())")
    @Mapping(target = "casos", ignore = true)
    @Mapping(target = "autorCatalogoId", ignore = true)
    @Mapping(source = "titulo", target = "titulo", defaultValue = "")
    @Mapping(source = "descripcion", target = "descripcion", defaultValue = "")
    @Mapping(source = "dificultad", target = "dificultad", defaultValue = "BASICO")
    Reto toEntity(RetoDominio dominio);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "creadoEn", ignore = true)
    @Mapping(target = "casos", ignore = true)
    @Mapping(target = "autorCatalogoId", ignore = true)
    void actualizarEntidad(RetoDominio dominio, @MappingTarget Reto entidad);

}
