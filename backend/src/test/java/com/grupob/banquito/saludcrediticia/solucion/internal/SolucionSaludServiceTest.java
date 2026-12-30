package com.grupob.banquito.saludcrediticia.solucion.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.gestioncartera.grpc.CuotaVencida;
import com.grupob.banquito.gestioncartera.grpc.Operacion;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteSaludService;
import com.grupob.banquito.saludcrediticia.expediente.ResumenExpedienteSalud;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.integracion.IntegracionExternaException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

/** Refinanciamiento (RF-28, RN-41 a RN-43) y reestructuración (RF-29, RN-44 a RN-46). */
class SolucionSaludServiceTest {

    private static final int ID = 2;
    private static final int ID_EXPEDIENTE = 20;
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 1);
    private static final String USUARIO = "1799999901";

    private final CarteraSolucionesCliente cartera = mock(CarteraSolucionesCliente.class);
    private final ExpedienteSaludService expedientes = mock(ExpedienteSaludService.class);
    private final ConsultaParametrizacionService parametros = mock(ConsultaParametrizacionService.class);
    private final RefinanciamientoRepository refinanciamientos = mock(RefinanciamientoRepository.class);
    private final ReestructuracionRepository reestructuraciones = mock(ReestructuracionRepository.class);
    private final SolucionSaludService servicio = new SolucionSaludService(cartera, expedientes, parametros, refinanciamientos,
            reestructuraciones);

    @BeforeEach
    void preparar() {
        conExpediente("EN_MORA");
        when(parametros.obtenerValorNumericoVigente("PAR-19", FECHA)).thenReturn(new BigDecimal("0.10"));
        when(parametros.obtenerValorNumericoVigente("PAR-20", FECHA)).thenReturn(new BigDecimal("3"));
        when(cartera.obtener(ID, USUARIO)).thenReturn(operacion(ID, "OP-2026-800105", 12, "10000.00"));
        when(cartera.cuotasVencidas(ID, FECHA, USUARIO)).thenReturn(List.of(cuotaVencida("0.0000", "0.00")));
        when(cartera.refinanciar(eq(ID), anyInt(), eq(FECHA), eq(USUARIO)))
                .thenReturn(operacion(7, "OP-2026-900000002", 36, "10044.88"));
        when(cartera.reestructurar(eq(ID), anyInt(), anyInt(), any(), eq(FECHA), eq(USUARIO)))
                .thenReturn(operacion(ID, "OP-2026-800105", 20, "10136.03"));
        when(refinanciamientos.save(any(Refinanciamiento.class))).thenAnswer(llamada -> llamada.getArgument(0));
        when(reestructuraciones.save(any(Reestructuracion.class))).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    void simulaElPagoInicialMinimoDel10PorCientoRedondeadoHaciaArriba() {
        SimulacionRefinanciamiento simulacion = servicio.simularRefinanciamiento(ID, FECHA, USUARIO);

        assertThat(simulacion.deudaMora()).isEqualByComparingTo("911.44");
        assertThat(simulacion.pagoInicialMinimo()).isEqualByComparingTo("91.15");
    }

    @Test
    void laDeudaSumaLaMoraAcumuladaQueFaltaPagar() {
        when(cartera.cuotasVencidas(ID, FECHA, USUARIO))
                .thenReturn(List.of(cuotaVencida("3.0000", "1.00"), cuotaVencida("0.0000", "0.00")));

        assertThat(servicio.simularRefinanciamiento(ID, FECHA, USUARIO).deudaMora()).isEqualByComparingTo("1824.88");
    }

    @Test
    void refinanciaConElPagoMinimoExacto() {
        RespuestaRefinanciamiento respuesta = servicio.refinanciar(ID, pago("91.15"), FECHA, USUARIO);

        assertThat(respuesta.idOperacionNueva()).isEqualTo(7);
        assertThat(respuesta.montoRefinanciado()).isEqualByComparingTo("10044.88");
        assertThat(respuesta.estado()).isEqualTo("FINALIZADO");
        InOrder orden = inOrder(cartera, refinanciamientos, expedientes);
        orden.verify(cartera).aplicarPagoInicial(any(), eq(ID), eq(new BigDecimal("91.15")), eq(FECHA), eq(USUARIO));
        orden.verify(cartera).refinanciar(ID, 36, FECHA, USUARIO);
        orden.verify(refinanciamientos).save(any());
        orden.verify(expedientes).marcarRegularizado(ID_EXPEDIENTE, USUARIO);
    }

    @Test
    void rechazaUnPagoInicialUnCentavoMenorAlMinimo() {
        assertThatThrownBy(() -> servicio.refinanciar(ID, pago("91.14"), FECHA, USUARIO))
                .isInstanceOf(SolucionNoPermitidaException.class).hasMessageContaining("91.15");
        verificarQueNoSeRefinancio();
    }

    @Test
    void noRefinanciaUnaOperacionSinDeudaEnMora() {
        when(cartera.cuotasVencidas(ID, FECHA, USUARIO)).thenReturn(List.of());

        assertThatThrownBy(() -> servicio.refinanciar(ID, pago("91.15"), FECHA, USUARIO))
                .isInstanceOf(SolucionNoPermitidaException.class);
        verificarQueNoSeRefinancio();
    }

    @Test
    void noAplicaSolucionesAUnaOperacionCastigada() {
        conExpediente("CASTIGADO");

        assertThatThrownBy(() -> servicio.refinanciar(ID, pago("91.15"), FECHA, USUARIO))
                .isInstanceOf(SolucionNoPermitidaException.class);
        assertThatThrownBy(() -> servicio.reestructurar(ID, new PeticionReestructuracion(18, 2, "motivo"), FECHA, USUARIO))
                .isInstanceOf(SolucionNoPermitidaException.class);
        verificarQueNoSeRefinancio();
        verificarQueNoSeReestructuro();
    }

    @Test
    void siCarteraFallaNoSeRegistraYElReintentoUsaElMismoPago() {
        when(cartera.refinanciar(eq(ID), anyInt(), eq(FECHA), eq(USUARIO)))
                .thenThrow(new IntegracionExternaException("Gestión de Cartera no respondió"));

        for (int intento = 0; intento < 2; intento++) {
            assertThatThrownBy(() -> servicio.refinanciar(ID, pago("91.15"), FECHA, USUARIO))
                    .isInstanceOf(IntegracionExternaException.class);
        }

        ArgumentCaptor<UUID> clave = ArgumentCaptor.forClass(UUID.class);
        verify(cartera, times(2)).aplicarPagoInicial(clave.capture(), eq(ID), any(), any(), any());
        assertThat(clave.getAllValues().get(0)).isEqualTo(clave.getAllValues().get(1));
        verify(refinanciamientos, never()).save(any());
        verify(expedientes, never()).marcarRegularizado(any(), any());
    }

    @Test
    void reestructuraYRegularizaElExpediente() {
        RespuestaReestructuracion respuesta = servicio.reestructurar(ID,
                new PeticionReestructuracion(18, 2, "Desempleo temporal"), FECHA, USUARIO);

        assertThat(respuesta.plazoAnterior()).isEqualTo(12);
        assertThat(respuesta.plazoNuevo()).isEqualTo(20);
        assertThat(respuesta.saldoCapital()).isEqualByComparingTo("10136.03");
        assertThat(respuesta.estado()).isEqualTo("APLICADA");
        ArgumentCaptor<Reestructuracion> registro = ArgumentCaptor.forClass(Reestructuracion.class);
        verify(reestructuraciones).save(registro.capture());
        assertThat(registro.getValue().getMotivo()).isEqualTo("Desempleo temporal");
        assertThat(registro.getValue().getGraciaParcialMeses()).isEqualTo(2);
        verify(expedientes).marcarRegularizado(ID_EXPEDIENTE, USUARIO);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 4})
    void rechazaUnaGraciaFueraDelLimiteDePar20(int gracia) {
        assertThatThrownBy(() -> servicio.reestructurar(ID, new PeticionReestructuracion(18, gracia, "motivo"), FECHA, USUARIO))
                .isInstanceOf(SolucionNoPermitidaException.class).hasMessageContaining("gracia");
        verificarQueNoSeReestructuro();
    }

    private void verificarQueNoSeRefinancio() {
        verify(cartera, never()).aplicarPagoInicial(any(), any(), any(), any(), any());
        verify(cartera, never()).refinanciar(any(), anyInt(), any(), any());
        verify(refinanciamientos, never()).save(any());
    }

    private void verificarQueNoSeReestructuro() {
        verify(cartera, never()).reestructurar(any(), anyInt(), anyInt(), any(), any(), any());
        verify(reestructuraciones, never()).save(any());
    }

    private void conExpediente(String estado) {
        when(expedientes.obtenerPorOperacion(ID)).thenReturn(new ResumenExpedienteSalud(ID_EXPEDIENTE, ID, 1, "TRAMO", estado,
                FECHA, UUID.randomUUID()));
    }

    private PeticionRefinanciamiento pago(String monto) {
        return new PeticionRefinanciamiento(new BigDecimal(monto), 36);
    }

    private CuotaVencida cuotaVencida(String moraAcumulada, String moraPagada) {
        return CuotaVencida.newBuilder().setCapitalPendiente("775.41").setInteresPendiente("130.03").setSeguroPendiente("6.00")
                .setMoraAcumulada(moraAcumulada).setMoraPagada(moraPagada).build();
    }

    private Operacion operacion(int id, String numero, int plazo, String monto) {
        return Operacion.newBuilder().setIdOperacion(id).setNumeroOperacion(numero).setIdSolicitud(id).setEstadoCartera("VENCIDA")
                .setDiasMora(1).setPlazoMeses(plazo).setMontoAprobado(monto).setSaldoCapital(monto).build();
    }
}
