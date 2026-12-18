package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;

public record EntradaClasificacionOperacion(
        Integer idOperacion,
        int diasMora,
        BigDecimal saldoCapital) {
}
