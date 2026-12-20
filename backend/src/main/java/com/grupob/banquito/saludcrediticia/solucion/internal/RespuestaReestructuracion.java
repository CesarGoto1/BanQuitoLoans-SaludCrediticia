package com.grupob.banquito.saludcrediticia.solucion.internal;

import java.math.BigDecimal;

public record RespuestaReestructuracion(Integer idReestructuracion, Integer idOperacion, String numeroOperacion, int plazoAnterior,
        int plazoNuevo, int graciaParcialMeses, BigDecimal saldoCapital, String estado) {
}
