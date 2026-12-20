package com.grupob.banquito.saludcrediticia.solucion.internal;

import java.math.BigDecimal;

public record SimulacionRefinanciamiento(Integer idOperacion, String numeroOperacion, String estadoCartera, int diasMora,
        BigDecimal saldoCapital, BigDecimal deudaMora, BigDecimal porcentajeMinimo, BigDecimal pagoInicialMinimo) {
}
