package com.grupob.banquito.saludcrediticia.solucion.internal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PeticionReestructuracion(
        @NotNull @Min(1) @Max(60) Integer plazoRestante,
        @NotNull @Min(0) @Max(3) Integer graciaParcialMeses,
        @NotBlank @Size(max = 4000) String motivo) {
}
