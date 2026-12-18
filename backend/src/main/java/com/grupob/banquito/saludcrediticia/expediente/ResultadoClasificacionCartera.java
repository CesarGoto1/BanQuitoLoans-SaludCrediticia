package com.grupob.banquito.saludcrediticia.expediente;

import java.time.LocalDate;
import java.util.List;

public record ResultadoClasificacionCartera(
        LocalDate fechaNegocio,
        int operacionesProcesadas,
        int cambiosEstado,
        int casosCastigoPropuestos,
        List<ResultadoClasificacionOperacion> detalles) {
}
