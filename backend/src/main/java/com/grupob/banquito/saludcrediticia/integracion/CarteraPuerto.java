package com.grupob.banquito.saludcrediticia.integracion;

public interface CarteraPuerto {

    ResultadoFormalizacionCartera formalizarOperacionRefinanciada(SolicitudFormalizacionCartera solicitud);

    String extinguirOperacionOriginal(Integer idOperacionOriginal, String claveComando, String usuario);

    void aplicarReestructuracionOperacion(SolicitudReestructuracionCartera solicitud);
}
