package com.grupob.banquito.saludcrediticia.expediente;

import java.time.LocalDate;
import java.util.UUID;

public record ResumenExpedienteSalud(
        Integer idExpedienteSalud,
        Integer idOperacion,
        int diasMora,
        String tramoCodigo,
        String estado,
        LocalDate ultimaEvaluacion,
        UUID uuidVersionTramo) {
}
