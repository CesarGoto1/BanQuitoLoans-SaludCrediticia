package com.grupob.banquito.saludcrediticia.expediente.internal;

import com.grupob.banquito.saludcrediticia.expediente.ExpedienteEstadoInvalidoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteNoEncontradoException;
import com.grupob.banquito.saludcrediticia.integracion.ParametrizacionNoDisponibleException;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.grupob.banquito.saludcrediticia.expediente")
public class ManejadorExcepcionExpediente {

    @ExceptionHandler(ExpedienteNoEncontradoException.class)
    public ProblemDetail manejarExpedienteNoEncontrado(ExpedienteNoEncontradoException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Expediente no encontrado", excepcion.getMessage());
    }

    @ExceptionHandler(CasoCastigoNoEncontradoException.class)
    public ProblemDetail manejarCasoCastigoNoEncontrado(CasoCastigoNoEncontradoException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Caso de castigo no encontrado", excepcion.getMessage());
    }

    @ExceptionHandler(ExpedienteEstadoInvalidoException.class)
    public ProblemDetail manejarEstadoInvalido(ExpedienteEstadoInvalidoException excepcion) {
        return problema(HttpStatus.CONFLICT, "Operación de salud crediticia no válida", excepcion.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail manejarConcurrencia(ObjectOptimisticLockingFailureException excepcion) {
        return problema(HttpStatus.CONFLICT, "Expediente modificado concurrentemente",
                "Otro proceso modificó el expediente al mismo tiempo. Intente nuevamente.");
    }

    @ExceptionHandler(ParametrizacionNoDisponibleException.class)
    public ProblemDetail manejarParametrizacionNoDisponible(ParametrizacionNoDisponibleException excepcion) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Parametrización no disponible", excepcion.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail manejarDatosInvalidos(MethodArgumentNotValidException excepcion) {
        String detalle = excepcion.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", detalle);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail manejarCuerpoIlegible(HttpMessageNotReadableException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El cuerpo de la petición no tiene el formato esperado.");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail manejarCabeceraFaltante(MissingRequestHeaderException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta la cabecera " + excepcion.getHeaderName() + ".");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail manejarParametroFaltante(MissingServletRequestParameterException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta el dato " + excepcion.getParameterName() + ".");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail manejarTipoInvalido(MethodArgumentTypeMismatchException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El dato " + excepcion.getName() + " no tiene el formato esperado.");
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
