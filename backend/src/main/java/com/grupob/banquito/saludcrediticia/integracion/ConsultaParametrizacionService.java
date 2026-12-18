package com.grupob.banquito.saludcrediticia.integracion;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface ConsultaParametrizacionService {

    BigDecimal obtenerValorNumericoVigente(String codigo, LocalDate fecha);

    TramoClasificacion clasificarDiasMora(int diasMora, LocalDate fecha);
}
