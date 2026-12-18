package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.util.List;

public record RespuestaDetalleExpediente(
        RespuestaExpedienteSalud expediente,
        List<RespuestaMoraDiaria> morasRecientes,
        List<RespuestaClasificacionSalud> clasificacionesRecientes) {
}
