package com.grupob.banquito.saludcrediticia.solucion.internal;

import com.grupob.banquito.saludcrediticia.expediente.ExpedienteEstadoInvalidoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteNoEncontradoException;
import com.grupob.banquito.saludcrediticia.integracion.IntegracionExternaException;
import com.grupob.banquito.saludcrediticia.integracion.ParametrizacionNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.grupob.banquito.saludcrediticia.solucion")
class ManejadorExcepcionSolucion {

    @ExceptionHandler(ExpedienteNoEncontradoException.class)
    ProblemDetail noEncontrado(ExpedienteNoEncontradoException excepcion) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                "La operación no tiene expediente de salud crediticia: solo se atienden operaciones que pasaron por mora. "
                        + excepcion.getMessage());
    }

    @ExceptionHandler({SolucionNoPermitidaException.class, ExpedienteEstadoInvalidoException.class})
    ProblemDetail noPermitida(RuntimeException excepcion) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, excepcion.getMessage());
    }

    @ExceptionHandler({IntegracionExternaException.class, ParametrizacionNoDisponibleException.class})
    ProblemDetail noDisponible(RuntimeException excepcion) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, excepcion.getMessage());
    }
}
