package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;

public record ResultadoMoraOperacion(
        Integer idOperacion,
        int diasMora,
        BigDecimal interesMoraDia,
        BigDecimal acumulado,
        boolean enCuentasOrden) {
}
