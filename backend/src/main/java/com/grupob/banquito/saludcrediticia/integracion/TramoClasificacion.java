package com.grupob.banquito.saludcrediticia.integracion;

import java.math.BigDecimal;
import java.util.UUID;

public record TramoClasificacion(
        String codigo,
        int diasDesde,
        Integer diasHasta,
        BigDecimal porcentajeProvision,
        String tratamientoMora,
        UUID uuidVersionTramo) {
}
