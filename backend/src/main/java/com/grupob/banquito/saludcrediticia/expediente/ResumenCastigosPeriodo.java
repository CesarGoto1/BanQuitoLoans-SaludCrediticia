package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;

public record ResumenCastigosPeriodo(
        int totalConfirmados,
        BigDecimal saldoTotalCastigado) {
}
