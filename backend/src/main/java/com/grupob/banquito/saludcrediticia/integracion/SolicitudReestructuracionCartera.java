package com.grupob.banquito.saludcrediticia.integracion;

public record SolicitudReestructuracionCartera(
        Integer idOperacion,
        int plazoAnterior,
        int plazoNuevo,
        int graciaParcialMeses,
        String motivo,
        String usuario) {
}
