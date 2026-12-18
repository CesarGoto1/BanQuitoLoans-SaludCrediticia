package com.grupob.banquito.saludcrediticia.integracion;

import java.math.BigDecimal;

public record SolicitudNuevaOriginacion(
        Integer idOperacionOriginal,
        BigDecimal montoRefinanciar,
        String claveComando,
        String usuario) {
}
