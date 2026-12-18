package com.grupob.banquito.saludcrediticia.expediente;

import java.math.BigDecimal;

public record EntradaMoraOperacion(
        Integer idOperacion,
        int diasMora,
        BigDecimal capitalVencido,
        BigDecimal tasaNominal) {
}
