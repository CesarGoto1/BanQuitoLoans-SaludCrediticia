package com.grupob.banquito.saludcrediticia.solucion.internal;

import com.grupob.banquito.gestioncartera.grpc.CuotaVencida;
import com.grupob.banquito.gestioncartera.grpc.GestionCarteraGrpcGrpc;
import com.grupob.banquito.gestioncartera.grpc.Operacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionAplicarPago;
import com.grupob.banquito.gestioncartera.grpc.PeticionListarCuotasVencidas;
import com.grupob.banquito.gestioncartera.grpc.PeticionObtenerSaldoOperacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionReestructurarOperacion;
import com.grupob.banquito.gestioncartera.grpc.PeticionRefinanciarOperacion;
import com.grupob.banquito.saludcrediticia.integracion.IntegracionExternaException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import jakarta.annotation.PreDestroy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class CarteraSolucionesCliente {

    private static final Metadata.Key<String> IDENTIFICACION = Metadata.Key.of("x-identificacion", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> ROL = Metadata.Key.of("x-rol", Metadata.ASCII_STRING_MARSHALLER);

    private final ManagedChannel canal;
    private final GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub base;

    CarteraSolucionesCliente(@Value("${banquito.cartera.grpc.host:localhost}") String host,
            @Value("${banquito.cartera.grpc.port:9103}") int puerto) {
        this.canal = ManagedChannelBuilder.forAddress(host, puerto).usePlaintext().build();
        this.base = GestionCarteraGrpcGrpc.newBlockingStub(canal);
    }

    @PreDestroy
    void cerrar() {
        canal.shutdown();
    }

    Operacion obtener(Integer idOperacion, String usuario) {
        return llamar(() -> stub(usuario).obtenerSaldoOperacion(PeticionObtenerSaldoOperacion.newBuilder()
                .setIdOperacion(idOperacion).build()).getOperacion());
    }

    List<CuotaVencida> cuotasVencidas(Integer idOperacion, LocalDate fecha, String usuario) {
        return llamar(() -> stub(usuario).listarCuotasVencidas(PeticionListarCuotasVencidas.newBuilder()
                .setIdOperacion(idOperacion).setFecha(fecha.toString()).build()).getCuotasList());
    }

    void aplicarPagoInicial(UUID uuidPago, Integer idOperacion, BigDecimal monto, LocalDate fecha, String usuario) {
        llamar(() -> stub(usuario).aplicarPago(PeticionAplicarPago.newBuilder()
                .setUuidCobro(uuidPago.toString())
                .setIdOperacion(idOperacion)
                .setMonto(monto.toPlainString())
                .setOrigenPago("ABONO_MANUAL")
                .setFechaPago(fecha.toString())
                .build()));
    }

    Operacion refinanciar(Integer idOperacion, int plazoMeses, LocalDate fecha, String usuario) {
        return llamar(() -> stub(usuario).refinanciarOperacion(PeticionRefinanciarOperacion.newBuilder()
                .setIdOperacion(idOperacion).setPlazoMeses(plazoMeses).setFecha(fecha.toString()).build()).getOperacion());
    }

    Operacion reestructurar(Integer idOperacion, int plazoRestante, int graciaMeses, String motivo, LocalDate fecha, String usuario) {
        return llamar(() -> stub(usuario).reestructurarOperacion(PeticionReestructurarOperacion.newBuilder()
                .setIdOperacion(idOperacion).setPlazoRestante(plazoRestante).setGraciaMeses(graciaMeses)
                .setMotivo(motivo).setFecha(fecha.toString()).build()).getOperacion());
    }

    private GestionCarteraGrpcGrpc.GestionCarteraGrpcBlockingStub stub(String usuario) {
        Metadata cabeceras = new Metadata();
        cabeceras.put(IDENTIFICACION, usuario);
        cabeceras.put(ROL, "ANALISTA");
        return base.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(cabeceras))
                .withDeadlineAfter(15, TimeUnit.SECONDS);
    }

    private <T> T llamar(java.util.function.Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (StatusRuntimeException excepcion) {
            if (excepcion.getStatus().getCode() == io.grpc.Status.Code.FAILED_PRECONDITION
                    || excepcion.getStatus().getCode() == io.grpc.Status.Code.INVALID_ARGUMENT
                    || excepcion.getStatus().getCode() == io.grpc.Status.Code.NOT_FOUND) {
                throw new SolucionNoPermitidaException(excepcion.getStatus().getDescription());
            }
            throw new IntegracionExternaException("Gestión de Cartera no respondió: " + excepcion.getStatus());
        }
    }
}
