package com.grupob.banquito.saludcrediticia.solucion.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PeticionRefinanciamiento(
        @NotNull @DecimalMin(value = "0.01") BigDecimal pagoInicial,
        @NotNull @Min(6) @Max(60) Integer plazoMeses) {
}
