package com.grupob.banquito.saludcrediticia.expediente.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GestionExpedienteService {

    Page<RespuestaExpedienteSalud> consultarExpedientes(
            EstadoExpedienteSalud estado,
            String tramoCodigo,
            Pageable paginacion);

    RespuestaDetalleExpediente consultarDetallePorOperacion(Integer idOperacion);

    Page<RespuestaCasoCastigo> consultarCasosCastigo(EstadoCasoCastigo estado, Pageable paginacion);

    RespuestaCasoCastigo confirmarCastigo(Integer idCasoCastigo, String usuario);
}
