package com.grupob.banquito.saludcrediticia.publicacion.internal;

import com.grupob.banquito.saludcrediticia.solucion.ConsultaSolucionesSalud;
import com.grupob.banquito.saludcrediticia.solucion.ResumenSolucionesSalud;
import com.grupob.banquito.saludcrediticia.expediente.EntradaClasificacionOperacion;
import com.grupob.banquito.saludcrediticia.expediente.EntradaMoraOperacion;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteEstadoInvalidoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteNoEncontradoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteSaludService;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoClasificacionCartera;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoProcesoMoraDiaria;
import com.grupob.banquito.saludcrediticia.expediente.ResumenCastigosPeriodo;
import com.grupob.banquito.saludcrediticia.expediente.ResumenExpedienteSalud;
import com.grupob.banquito.saludcrediticia.grpc.DetalleClasificacionResultado;
import com.grupob.banquito.saludcrediticia.grpc.DetalleMoraResultado;
import com.grupob.banquito.saludcrediticia.grpc.PeticionClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.PeticionConsultarExpediente;
import com.grupob.banquito.saludcrediticia.grpc.PeticionListarExpedientesFecha;
import com.grupob.banquito.saludcrediticia.grpc.PeticionProcesarMoraDiaria;
import com.grupob.banquito.saludcrediticia.grpc.PeticionResumenSalud;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaClasificarCartera;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaExpedienteSalud;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaListarExpedientesFecha;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaProcesarMoraDiaria;
import com.grupob.banquito.saludcrediticia.grpc.RespuestaResumenSalud;
import com.grupob.banquito.saludcrediticia.grpc.SaludCrediticiaGrpcGrpc;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.integracion.ParametrizacionNoDisponibleException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class SaludCrediticiaGrpcController extends SaludCrediticiaGrpcGrpc.SaludCrediticiaGrpcImplBase {

    private final ExpedienteSaludService expedienteSaludService;
    private final ConsultaParametrizacionService consultaParametrizacionService;
    private final ConsultaSolucionesSalud solucionesSalud;

    public SaludCrediticiaGrpcController(ExpedienteSaludService expedienteSaludService,
            ConsultaParametrizacionService consultaParametrizacionService, ConsultaSolucionesSalud solucionesSalud) {
        this.expedienteSaludService = expedienteSaludService;
        this.consultaParametrizacionService = consultaParametrizacionService;
        this.solucionesSalud = solucionesSalud;
    }

    @Override
    public void procesarMoraDiaria(PeticionProcesarMoraDiaria peticion, StreamObserver<RespuestaProcesarMoraDiaria> observador) {
        responder(observador, () -> {
            ResultadoProcesoMoraDiaria resultado = expedienteSaludService.procesarMoraDiaria(LocalDate.parse(peticion.getFechaNegocio()),
                    peticion.getOperacionesList().stream()
                            .map(operacion -> new EntradaMoraOperacion(operacion.getIdOperacion(), operacion.getDiasMora(),
                                    new BigDecimal(operacion.getCapitalVencido()), new BigDecimal(operacion.getTasaNominal())))
                            .toList(),
                    peticion.getUsuario());
            return RespuestaProcesarMoraDiaria.newBuilder()
                    .setFechaNegocio(resultado.fechaNegocio().toString())
                    .setOperacionesProcesadas(resultado.operacionesProcesadas())
                    .setTotalMoraResultados(resultado.totalMoraResultados().toPlainString())
                    .setTotalMoraCuentasOrden(resultado.totalMoraCuentasOrden().toPlainString())
                    .addAllDetalles(resultado.detalles().stream()
                            .map(detalle -> DetalleMoraResultado.newBuilder()
                                    .setIdOperacion(detalle.idOperacion())
                                    .setDiasMora(detalle.diasMora())
                                    .setInteresMoraDia(detalle.interesMoraDia().toPlainString())
                                    .setAcumulado(detalle.acumulado().toPlainString())
                                    .setEnCuentasOrden(detalle.enCuentasOrden())
                                    .build())
                            .toList())
                    .build();
        });
    }

    @Override
    public void clasificarCartera(PeticionClasificarCartera peticion, StreamObserver<RespuestaClasificarCartera> observador) {
        responder(observador, () -> {
            ResultadoClasificacionCartera resultado = expedienteSaludService.clasificarCartera(LocalDate.parse(peticion.getFechaNegocio()),
                    peticion.getOperacionesList().stream()
                            .map(operacion -> new EntradaClasificacionOperacion(operacion.getIdOperacion(), operacion.getDiasMora(),
                                    new BigDecimal(operacion.getSaldoCapital())))
                            .toList(),
                    peticion.getUsuario());
            return RespuestaClasificarCartera.newBuilder()
                    .setFechaNegocio(resultado.fechaNegocio().toString())
                    .setOperacionesProcesadas(resultado.operacionesProcesadas())
                    .setCambiosEstado(resultado.cambiosEstado())
                    .setCasosCastigoPropuestos(resultado.casosCastigoPropuestos())
                    .addAllDetalles(resultado.detalles().stream()
                            .map(detalle -> DetalleClasificacionResultado.newBuilder()
                                    .setIdOperacion(detalle.idOperacion())
                                    .setDiasMora(detalle.diasMora())
                                    .setEstadoAnterior(texto(detalle.estadoAnterior()))
                                    .setEstadoNuevo(texto(detalle.estadoNuevo()))
                                    .setTramoCodigo(texto(detalle.tramoCodigo()))
                                    .setPorcentajeProvision(detalle.porcentajeProvision() == null ? "0"
                                            : detalle.porcentajeProvision().toPlainString())
                                    .setUuidVersionTramo(detalle.uuidVersionTramo() == null ? "" : detalle.uuidVersionTramo().toString())
                                    .setCandidataCastigo(detalle.candidataCastigo())
                                    .build())
                            .toList())
                    .build();
        });
    }

    @Override
    public void consultarExpedienteOperacion(PeticionConsultarExpediente peticion, StreamObserver<RespuestaExpedienteSalud> observador) {
        responder(observador, () -> convertir(expedienteSaludService.obtenerPorOperacion(peticion.getIdOperacion())));
    }

    @Override
    public void listarExpedientesPorFecha(PeticionListarExpedientesFecha peticion,
            StreamObserver<RespuestaListarExpedientesFecha> observador) {
        responder(observador, () -> {
            LocalDate fecha = LocalDate.parse(peticion.getFechaNegocio());
            Map<Integer, String> porcentajes = new HashMap<>();
            return RespuestaListarExpedientesFecha.newBuilder()
                    .setFechaNegocio(fecha.toString())
                    .addAllExpedientes(expedienteSaludService.listarClasificacionesPorFecha(fecha).stream()
                            .map(expediente -> convertir(expediente).toBuilder()
                                    .setPorcentajeProvision(porcentajes.computeIfAbsent(expediente.diasMora(),
                                            dias -> consultaParametrizacionService.clasificarDiasMora(dias, fecha)
                                                    .porcentajeProvision().toPlainString()))
                                    .build())
                            .toList())
                    .build();
        });
    }

    @Override
    public void consultarResumenSaludCrediticia(PeticionResumenSalud peticion, StreamObserver<RespuestaResumenSalud> observador) {
        responder(observador, () -> {
            LocalDate desde = LocalDate.parse(peticion.getFechaDesde());
            LocalDate hasta = LocalDate.parse(peticion.getFechaHasta());
            ResumenCastigosPeriodo castigos = expedienteSaludService.resumirCastigosConfirmados(desde, hasta);
            ResumenSolucionesSalud soluciones = solucionesSalud.resumir(desde, hasta);
            return RespuestaResumenSalud.newBuilder()
                    .setFechaDesde(desde.toString())
                    .setFechaHasta(hasta.toString())
                    .setTotalRefinanciamientosFinalizados((int) soluciones.refinanciamientosFinalizados())
                    .setTotalReestructuracionesAplicadas((int) soluciones.reestructuracionesAplicadas())
                    .setTotalCasosCastigoConfirmados(castigos.totalConfirmados())
                    .setSaldoTotalCastigado(castigos.saldoTotalCastigado().toPlainString())
                    .build();
        });
    }

    private RespuestaExpedienteSalud convertir(ResumenExpedienteSalud expediente) {
        return RespuestaExpedienteSalud.newBuilder()
                .setIdExpedienteSalud(expediente.idExpedienteSalud())
                .setIdOperacion(expediente.idOperacion())
                .setDiasMora(expediente.diasMora())
                .setTramoCodigo(texto(expediente.tramoCodigo()))
                .setEstado(texto(expediente.estado()))
                .setUltimaEvaluacion(expediente.ultimaEvaluacion() == null ? "" : expediente.ultimaEvaluacion().toString())
                .setUuidVersionTramo(expediente.uuidVersionTramo() == null ? "" : expediente.uuidVersionTramo().toString())
                .build();
    }

    private String texto(String valor) {
        return valor == null ? "" : valor;
    }

    private <R> void responder(StreamObserver<R> observador, Supplier<R> accion) {
        R respuesta;
        try {
            respuesta = accion.get();
        } catch (ExpedienteNoEncontradoException excepcion) {
            observador.onError(error(Status.NOT_FOUND, excepcion.getMessage()));
            return;
        } catch (ExpedienteEstadoInvalidoException excepcion) {
            observador.onError(error(Status.FAILED_PRECONDITION, excepcion.getMessage()));
            return;
        } catch (ParametrizacionNoDisponibleException excepcion) {
            observador.onError(error(Status.UNAVAILABLE, excepcion.getMessage()));
            return;
        } catch (IllegalArgumentException | DateTimeParseException | NullPointerException excepcion) {
            observador.onError(error(Status.INVALID_ARGUMENT, "Datos no válidos: " + excepcion.getMessage()));
            return;
        }
        observador.onNext(respuesta);
        observador.onCompleted();
    }

    private StatusRuntimeException error(Status estado, String mensaje) {
        return estado.withDescription(mensaje).asRuntimeException();
    }
}
