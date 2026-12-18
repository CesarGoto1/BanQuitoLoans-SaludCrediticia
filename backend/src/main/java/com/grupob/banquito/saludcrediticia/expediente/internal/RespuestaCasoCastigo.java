package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RespuestaCasoCastigo(
        Integer idCasoCastigo,
        Integer idExpedienteSalud,
        Integer idOperacion,
        LocalDate fechaNegocio,
        int diasMora,
        BigDecimal saldoCastigado,
        BigDecimal provisionExigida,
        String estado) {

    public static RespuestaCasoCastigo desde(CasoCastigo caso) {
        return new RespuestaCasoCastigo(
                caso.getIdCasoCastigo(),
                caso.getExpediente().getIdExpedienteSalud(),
                caso.getExpediente().getIdOperacion(),
                caso.getFechaNegocio(),
                caso.getDiasMora(),
                caso.getSaldoCastigado(),
                caso.getProvisionExigida(),
                caso.getEstado().name());
    }
}
