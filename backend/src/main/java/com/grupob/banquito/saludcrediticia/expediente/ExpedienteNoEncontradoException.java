package com.grupob.banquito.saludcrediticia.expediente;

public class ExpedienteNoEncontradoException extends RuntimeException {

    public ExpedienteNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
