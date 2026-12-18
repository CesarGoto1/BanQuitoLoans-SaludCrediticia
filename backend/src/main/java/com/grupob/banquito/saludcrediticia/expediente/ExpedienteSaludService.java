package com.grupob.banquito.saludcrediticia.expediente;

import java.time.LocalDate;
import java.util.List;

public interface ExpedienteSaludService {

    ResumenExpedienteSalud obtenerPorOperacion(Integer idOperacion);

    ResumenExpedienteSalud obtenerPorId(Integer idExpedienteSalud);

    ResultadoProcesoMoraDiaria procesarMoraDiaria(
            LocalDate fechaNegocio,
            List<EntradaMoraOperacion> operaciones,
            String usuario);

    ResultadoClasificacionCartera clasificarCartera(
            LocalDate fechaNegocio,
            List<EntradaClasificacionOperacion> operaciones,
            String usuario);

    List<ResumenExpedienteSalud> listarClasificacionesPorFecha(LocalDate fechaNegocio);

    void marcarRegularizado(Integer idExpedienteSalud, String usuario);

    ResumenCastigosPeriodo resumirCastigosConfirmados(LocalDate fechaDesde, LocalDate fechaHasta);
}
