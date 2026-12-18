package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;
import java.util.UUID;

public record ResultadoClasificacionOperacion(
        Integer idOperacion,
        int diasMora,
        String estadoAnterior,
        String estadoNuevo,
        String tramoCodigo,
        BigDecimal porcentajeProvision,
        UUID uuidVersionTramo,
        boolean candidataCastigo) {
}
