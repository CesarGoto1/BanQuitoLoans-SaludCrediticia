package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RespuestaExpedienteSalud(
        Integer idExpedienteSalud,
        Integer idOperacion,
        int diasMora,
        String tramoCodigo,
        String estado,
        LocalDate ultimaEvaluacion,
        OffsetDateTime actualizadoEn,
        UUID uuidVersionTramo) {

    public static RespuestaExpedienteSalud desde(ExpedienteSalud expediente) {
        return new RespuestaExpedienteSalud(
                expediente.getIdExpedienteSalud(),
                expediente.getIdOperacion(),
                expediente.getDiasMora(),
                expediente.getTramoCodigo(),
                expediente.getEstado().name(),
                expediente.getUltimaEvaluacion(),
                expediente.getActualizadoEn(),
                expediente.getUuidVersionTramo());
    }
}
