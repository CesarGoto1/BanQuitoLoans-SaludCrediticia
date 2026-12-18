package com.grupob.banquito.saludcrediticia.integracion.internal;

import com.grupob.banquito.saludcrediticia.integracion.CarteraPuerto;
import com.grupob.banquito.saludcrediticia.integracion.IntegracionExternaException;
import com.grupob.banquito.saludcrediticia.integracion.ResultadoFormalizacionCartera;
import com.grupob.banquito.saludcrediticia.integracion.SolicitudFormalizacionCartera;
import com.grupob.banquito.saludcrediticia.integracion.SolicitudReestructuracionCartera;
import org.springframework.stereotype.Service;

@Service
public class AdaptadorCarteraPendiente implements CarteraPuerto {

    @Override
    public ResultadoFormalizacionCartera formalizarOperacionRefinanciada(SolicitudFormalizacionCartera solicitud) {
        throw new IntegracionExternaException("El contrato gRPC de Gestión de Cartera aún no está configurado.");
    }

    @Override
    public String extinguirOperacionOriginal(Integer idOperacionOriginal, String claveComando, String usuario) {
        throw new IntegracionExternaException("El contrato gRPC de Gestión de Cartera aún no está configurado.");
    }

    @Override
    public void aplicarReestructuracionOperacion(SolicitudReestructuracionCartera solicitud) {
        throw new IntegracionExternaException("El contrato gRPC de Gestión de Cartera aún no está configurado.");
    }
}
