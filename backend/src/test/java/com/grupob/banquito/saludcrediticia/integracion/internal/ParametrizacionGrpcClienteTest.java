package com.grupob.banquito.saludcrediticia.integracion.internal;

import com.grupob.banquito.parametrizacion.grpc.ParametrizacionGrpcGrpc;
import com.grupob.banquito.parametrizacion.grpc.PeticionClasificarDiasMora;
import com.grupob.banquito.parametrizacion.grpc.PeticionObtenerValorParametro;
import com.grupob.banquito.parametrizacion.grpc.RespuestaClasificarDiasMora;
import com.grupob.banquito.parametrizacion.grpc.RespuestaObtenerValorParametro;
import com.grupob.banquito.parametrizacion.grpc.TramoCartera;
import com.grupob.banquito.parametrizacion.grpc.ValorParametro;
import com.grupob.banquito.saludcrediticia.integracion.ParametrizacionNoDisponibleException;
import com.grupob.banquito.saludcrediticia.integracion.TramoClasificacion;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParametrizacionGrpcClienteTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub stub;
    private ParametrizacionGrpcCliente cliente;

    @BeforeEach
    void preparar() {
        stub = mock(ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub.class);
        cliente = new ParametrizacionGrpcCliente(stub);
    }

    @Test
    void obtieneValorNumericoVigenteYRechazaSiEstaVacioOFallaGrpc() {
        when(stub.obtenerValorParametro(any(PeticionObtenerValorParametro.class)))
                .thenReturn(RespuestaObtenerValorParametro.newBuilder()
                        .setValorParametro(ValorParametro.newBuilder()
                                .setCodigo("PAR-10")
                                .setTipo("NUMERICO")
                                .setValorNumerico("1.10")
                                .build())
                        .build());

        BigDecimal factorMora = cliente.obtenerValorNumericoVigente("PAR-10", FECHA);
        assertThat(factorMora).isEqualByComparingTo("1.10");

        when(stub.obtenerValorParametro(any(PeticionObtenerValorParametro.class)))
                .thenReturn(RespuestaObtenerValorParametro.newBuilder()
                        .setValorParametro(ValorParametro.newBuilder().setCodigo("PAR-14").build())
                        .build());
        assertThatThrownBy(() -> cliente.obtenerValorNumericoVigente("PAR-14", FECHA))
                .isInstanceOf(ParametrizacionNoDisponibleException.class);

        when(stub.obtenerValorParametro(any(PeticionObtenerValorParametro.class)))
                .thenThrow(new StatusRuntimeException(Status.UNAVAILABLE.withDescription("Sin conexión")));
        assertThatThrownBy(() -> cliente.obtenerValorNumericoVigente("PAR-10", FECHA))
                .isInstanceOf(ParametrizacionNoDisponibleException.class);
    }

    @Test
    void clasificaDiasMoraConYSinDiasHastaYTraduceErroresGrpc() {
        UUID uuidTramo3 = UUID.randomUUID();
        when(stub.clasificarDiasMora(any(PeticionClasificarDiasMora.class)))
                .thenReturn(RespuestaClasificarDiasMora.newBuilder()
                        .setTramoCartera(TramoCartera.newBuilder()
                                .setCodigo("VENCIDA_31_90")
                                .setDiasDesde(31)
                                .setDiasHasta(90)
                                .setPorcentajeProvision("0.2500")
                                .setTratamientoMora("DEVENGA")
                                .setUuidVersionTramo(uuidTramo3.toString())
                                .build())
                        .build());

        TramoClasificacion tramoCerrado = cliente.clasificarDiasMora(45, FECHA);
        assertThat(tramoCerrado.codigo()).isEqualTo("VENCIDA_31_90");
        assertThat(tramoCerrado.diasHasta()).isEqualTo(90);
        assertThat(tramoCerrado.porcentajeProvision()).isEqualByComparingTo("0.2500");
        assertThat(tramoCerrado.uuidVersionTramo()).isEqualTo(uuidTramo3);

        UUID uuidTramo5 = UUID.randomUUID();
        when(stub.clasificarDiasMora(any(PeticionClasificarDiasMora.class)))
                .thenReturn(RespuestaClasificarDiasMora.newBuilder()
                        .setTramoCartera(TramoCartera.newBuilder()
                                .setCodigo("CASTIGADA")
                                .setDiasDesde(181)
                                .setPorcentajeProvision("1.0000")
                                .setTratamientoMora("NO_DEVENGA")
                                .setUuidVersionTramo(uuidTramo5.toString())
                                .build())
                        .build());

        TramoClasificacion tramoAbierto = cliente.clasificarDiasMora(185, FECHA);
        assertThat(tramoAbierto.codigo()).isEqualTo("CASTIGADA");
        assertThat(tramoAbierto.diasHasta()).isNull();
        assertThat(tramoAbierto.porcentajeProvision()).isEqualByComparingTo("1.0000");
        assertThat(tramoAbierto.uuidVersionTramo()).isEqualTo(uuidTramo5);

        when(stub.clasificarDiasMora(any(PeticionClasificarDiasMora.class)))
                .thenThrow(new StatusRuntimeException(Status.NOT_FOUND.withDescription("Tramo no encontrado")));
        assertThatThrownBy(() -> cliente.clasificarDiasMora(185, FECHA))
                .isInstanceOf(ParametrizacionNoDisponibleException.class);
    }
}
