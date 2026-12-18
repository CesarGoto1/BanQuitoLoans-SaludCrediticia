package com.grupob.banquito.saludcrediticia.integracion;

public class ParametrizacionNoDisponibleException extends RuntimeException {

    public ParametrizacionNoDisponibleException(String mensaje) {
        super(mensaje);
    }

    public ParametrizacionNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
