package com.grupob.banquito.saludcrediticia.solucion;

import java.time.LocalDate;

public interface ConsultaSolucionesSalud {

    ResumenSolucionesSalud resumir(LocalDate fechaDesde, LocalDate fechaHasta);
}
