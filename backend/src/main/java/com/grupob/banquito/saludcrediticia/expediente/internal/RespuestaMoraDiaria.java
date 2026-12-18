package com.grupob.banquito.saludcrediticia.expediente.internal;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RespuestaMoraDiaria(
        Integer idMoraDiaria,
        LocalDate fechaMora,
        int diasMora,
        BigDecimal capitalVencido,
        BigDecimal interesMoraDia,
        BigDecimal acumulado,
        boolean enCuentasOrden) {

    public static RespuestaMoraDiaria desde(MoraDiaria mora) {
        return new RespuestaMoraDiaria(
                mora.getIdMoraDiaria(),
                mora.getFechaMora(),
                mora.getDiasMora(),
                mora.getCapitalVencido(),
                mora.getInteresMoraDia(),
                mora.getAcumulado(),
                Boolean.TRUE.equals(mora.getEnCuentasOrden()));
    }
}
