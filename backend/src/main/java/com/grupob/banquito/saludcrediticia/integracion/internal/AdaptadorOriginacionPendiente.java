package com.grupob.banquito.saludcrediticia.integracion.internal;

import com.grupob.banquito.saludcrediticia.integracion.IntegracionExternaException;
import com.grupob.banquito.saludcrediticia.integracion.OriginacionPuerto;
import com.grupob.banquito.saludcrediticia.integracion.ResultadoSolicitudOriginacion;
import com.grupob.banquito.saludcrediticia.integracion.SolicitudNuevaOriginacion;
import org.springframework.stereotype.Service;

@Service
public class AdaptadorOriginacionPendiente implements OriginacionPuerto {

    @Override
    public ResultadoSolicitudOriginacion crearSolicitudRefinanciamiento(SolicitudNuevaOriginacion solicitud) {
        throw new IntegracionExternaException("El contrato gRPC de Originación aún no está configurado.");
    }
}
