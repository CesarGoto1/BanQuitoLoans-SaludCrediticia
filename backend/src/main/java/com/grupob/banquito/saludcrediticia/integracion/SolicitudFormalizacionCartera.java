package com.grupob.banquito.saludcrediticia.integracion;

public record SolicitudFormalizacionCartera(
        Integer idOperacionOriginal,
        Integer idSolicitudNueva,
        String claveFormalizacion,
        String usuario) {
}
