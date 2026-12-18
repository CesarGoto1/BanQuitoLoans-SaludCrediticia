package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.util.UUID;

public record RespuestaClasificacionSalud(
        Integer idClasificacionSalud,
        LocalDate fechaNegocio,
        int diasMora,
        UUID uuidVersionTramo) {

    public static RespuestaClasificacionSalud desde(ClasificacionSalud clasificacion) {
        return new RespuestaClasificacionSalud(
                clasificacion.getIdClasificacionSalud(),
                clasificacion.getFechaNegocio(),
                clasificacion.getDiasMora(),
                clasificacion.getUuidVersionTramo());
    }
}
