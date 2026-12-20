package com.grupob.banquito.saludcrediticia.solucion.internal;

import java.math.BigDecimal;

public record RespuestaRefinanciamiento(Integer idRefinanciamiento, Integer idOperacionOriginal, String numeroOperacionOriginal,
        Integer idOperacionNueva, String numeroOperacionNueva, BigDecimal deudaMora, BigDecimal pagoInicial,
        BigDecimal montoRefinanciado, int plazoMeses, String estado) {
}
