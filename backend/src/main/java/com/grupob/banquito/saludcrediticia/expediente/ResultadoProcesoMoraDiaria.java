package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ResultadoProcesoMoraDiaria(
        LocalDate fechaNegocio,
        int operacionesProcesadas,
        BigDecimal totalMoraResultados,
        BigDecimal totalMoraCuentasOrden,
        List<ResultadoMoraOperacion> detalles) {
}
