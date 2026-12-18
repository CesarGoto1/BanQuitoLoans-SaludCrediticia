package com.grupob.banquito.saludcrediticia.expediente.internal;

import com.grupob.banquito.saludcrediticia.expediente.EntradaClasificacionOperacion;
import com.grupob.banquito.saludcrediticia.expediente.EntradaMoraOperacion;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteEstadoInvalidoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteNoEncontradoException;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoClasificacionCartera;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoProcesoMoraDiaria;
import com.grupob.banquito.saludcrediticia.expediente.ResumenCastigosPeriodo;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.integracion.TramoClasificacion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExpedienteSaludServiceImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 12, 10);

    private ExpedienteSaludRepository expedienteSaludRepository;
    private MoraDiariaRepository moraDiariaRepository;
    private ClasificacionSaludRepository clasificacionSaludRepository;
    private CasoCastigoRepository casoCastigoRepository;
    private ConsultaParametrizacionService consultaParametrizacionService;
    private ExpedienteSaludServiceImpl service;

    @BeforeEach
    void preparar() {
        expedienteSaludRepository = mock(ExpedienteSaludRepository.class);
        moraDiariaRepository = mock(MoraDiariaRepository.class);
        clasificacionSaludRepository = mock(ClasificacionSaludRepository.class);
        casoCastigoRepository = mock(CasoCastigoRepository.class);
        consultaParametrizacionService = mock(ConsultaParametrizacionService.class);
        service = new ExpedienteSaludServiceImpl(
                expedienteSaludRepository,
                moraDiariaRepository,
                clasificacionSaludRepository,
                casoCastigoRepository,
                consultaParametrizacionService);
        when(consultaParametrizacionService.obtenerValorNumericoVigente("PAR-10", FECHA))
                .thenReturn(new BigDecimal("1.10"));
        when(consultaParametrizacionService.obtenerValorNumericoVigente("PAR-11", FECHA))
                .thenReturn(new BigDecimal("360"));
        when(expedienteSaludRepository.save(any(ExpedienteSalud.class))).thenAnswer(invocacion -> {
            ExpedienteSalud expediente = invocacion.getArgument(0);
            if (expediente.getIdExpedienteSalud() == null) {
                expediente.setIdExpedienteSalud(1);
            }
            return expediente;
        });
        when(moraDiariaRepository.save(any(MoraDiaria.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(clasificacionSaludRepository.save(any(ClasificacionSalud.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(casoCastigoRepository.save(any(CasoCastigo.class))).thenAnswer(invocacion -> {
            CasoCastigo caso = invocacion.getArgument(0);
            if (caso.getIdCasoCastigo() == null) {
                caso.setIdCasoCastigo(10);
            }
            return caso;
        });
    }

    @Test
    void calculaMoraDiariaExactaSegunEjemploReferenciaV2() {
        ExpedienteSalud expediente = expediente(1, 1001, 10, EstadoExpedienteSalud.EN_MORA);
        MoraDiaria dia9 = new MoraDiaria(9);
        dia9.setExpediente(expediente);
        dia9.setFechaMora(FECHA.minusDays(1));
        dia9.setAcumulado(new BigDecimal("3.3273"));

        when(expedienteSaludRepository.findByIdOperacion(1001)).thenReturn(Optional.of(expediente));
        when(moraDiariaRepository.findByExpedienteIdExpedienteSaludAndFechaMora(1, FECHA)).thenReturn(Optional.empty());
        when(moraDiariaRepository.findFirstByExpedienteIdExpedienteSaludAndFechaMoraBeforeOrderByFechaMoraDesc(1, FECHA))
                .thenReturn(Optional.of(dia9));

        ResultadoProcesoMoraDiaria resultado = service.procesarMoraDiaria(
                FECHA,
                List.of(new EntradaMoraOperacion(1001, 10, new BigDecimal("775.41"), new BigDecimal("0.156042"))),
                "EOD");

        assertThat(resultado.operacionesProcesadas()).isEqualTo(1);
        assertThat(resultado.totalMoraResultados()).isEqualByComparingTo("0.3697");
        assertThat(resultado.totalMoraCuentasOrden()).isEqualByComparingTo("0.0000");
        assertThat(resultado.detalles().getFirst().interesMoraDia()).isEqualByComparingTo("0.3697");
        assertThat(resultado.detalles().getFirst().acumulado()).isEqualByComparingTo("3.6970");
        assertThat(resultado.detalles().getFirst().acumulado().setScale(2, RoundingMode.HALF_UP))
                .isEqualByComparingTo("3.70");
        assertThat(resultado.detalles().getFirst().enCuentasOrden()).isFalse();
    }

    @Test
    void separaMoraEnCuentasDeOrdenDesdeDia91() {
        ExpedienteSalud exp90 = expediente(1, 1001, 90, EstadoExpedienteSalud.EN_MORA);
        ExpedienteSalud exp91 = expediente(2, 1002, 91, EstadoExpedienteSalud.EN_LITIGIO);
        when(expedienteSaludRepository.findByIdOperacion(1001)).thenReturn(Optional.of(exp90));
        when(expedienteSaludRepository.findByIdOperacion(1002)).thenReturn(Optional.of(exp91));
        when(moraDiariaRepository.findByExpedienteIdExpedienteSaludAndFechaMora(any(), any())).thenReturn(Optional.empty());
        when(moraDiariaRepository.findFirstByExpedienteIdExpedienteSaludAndFechaMoraBeforeOrderByFechaMoraDesc(any(), any()))
                .thenReturn(Optional.empty());

        ResultadoProcesoMoraDiaria resultado = service.procesarMoraDiaria(
                FECHA,
                List.of(
                        new EntradaMoraOperacion(1001, 90, new BigDecimal("1000.00"), new BigDecimal("0.1500")),
                        new EntradaMoraOperacion(1002, 91, new BigDecimal("1000.00"), new BigDecimal("0.1500"))),
                "EOD");

        assertThat(resultado.detalles().get(0).enCuentasOrden()).isFalse();
        assertThat(resultado.detalles().get(1).enCuentasOrden()).isTrue();
        assertThat(resultado.totalMoraResultados()).isGreaterThan(BigDecimal.ZERO);
        assertThat(resultado.totalMoraCuentasOrden()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    void noAcumulaMoraNiRevierteEstadoEnOperacionCastigada() {
        ExpedienteSalud castigado = expediente(1, 1001, 185, EstadoExpedienteSalud.CASTIGADO);
        UUID uuidAlDia = UUID.randomUUID();
        when(expedienteSaludRepository.findByIdOperacion(1001)).thenReturn(Optional.of(castigado));
        when(consultaParametrizacionService.clasificarDiasMora(0, FECHA))
                .thenReturn(new TramoClasificacion("AL_DIA", 0, 0, new BigDecimal("0.0100"), "DEVENGA", uuidAlDia));
        when(clasificacionSaludRepository.findByExpedienteIdExpedienteSaludAndFechaNegocio(1, FECHA))
                .thenReturn(Optional.empty());

        ResultadoProcesoMoraDiaria mora = service.procesarMoraDiaria(
                FECHA,
                List.of(new EntradaMoraOperacion(1001, 185, new BigDecimal("500.00"), new BigDecimal("0.1500"))),
                "EOD");
        assertThat(mora.operacionesProcesadas()).isZero();
        verify(moraDiariaRepository, never()).save(any());

        ResultadoClasificacionCartera clasificacion = service.clasificarCartera(
                FECHA,
                List.of(new EntradaClasificacionOperacion(1001, 0, new BigDecimal("500.00"))),
                "EOD");
        assertThat(clasificacion.detalles().getFirst().estadoNuevo()).isEqualTo("CASTIGADO");
        assertThat(castigado.getEstado()).isEqualTo(EstadoExpedienteSalud.CASTIGADO);
    }

    @Test
    void garantizaIdempotenciaDiariaEnMora() {
        ExpedienteSalud expediente = expediente(1, 1001, 15, EstadoExpedienteSalud.EN_MORA);
        MoraDiaria yaRegistrada = new MoraDiaria(55);
        yaRegistrada.setExpediente(expediente);
        yaRegistrada.setFechaMora(FECHA);
        yaRegistrada.setDiasMora(15);
        yaRegistrada.setInteresMoraDia(new BigDecimal("0.5000"));
        yaRegistrada.setAcumulado(new BigDecimal("7.5000"));
        yaRegistrada.setEnCuentasOrden(false);

        when(expedienteSaludRepository.findByIdOperacion(1001)).thenReturn(Optional.of(expediente));
        when(moraDiariaRepository.findByExpedienteIdExpedienteSaludAndFechaMora(1, FECHA))
                .thenReturn(Optional.of(yaRegistrada));

        ResultadoProcesoMoraDiaria resultado = service.procesarMoraDiaria(
                FECHA,
                List.of(new EntradaMoraOperacion(1001, 15, new BigDecimal("1000.00"), new BigDecimal("0.1500"))),
                "EOD");

        assertThat(resultado.totalMoraResultados()).isEqualByComparingTo("0.5000");
        verify(moraDiariaRepository, never()).save(any());
    }

    @Test
    void clasificaFronterasYProponeCasoCastigoEnDia181() {
        UUID u30 = UUID.randomUUID();
        UUID u91 = UUID.randomUUID();
        UUID u181 = UUID.randomUUID();
        ExpedienteSalud e30 = expediente(1, 101, 29, EstadoExpedienteSalud.EN_MORA);
        ExpedienteSalud e91 = expediente(2, 102, 90, EstadoExpedienteSalud.EN_MORA);
        ExpedienteSalud e181 = expediente(3, 103, 180, EstadoExpedienteSalud.EN_LITIGIO);

        when(expedienteSaludRepository.findByIdOperacion(101)).thenReturn(Optional.of(e30));
        when(expedienteSaludRepository.findByIdOperacion(102)).thenReturn(Optional.of(e91));
        when(expedienteSaludRepository.findByIdOperacion(103)).thenReturn(Optional.of(e181));
        when(consultaParametrizacionService.clasificarDiasMora(30, FECHA))
                .thenReturn(new TramoClasificacion("VENCIDA_1_30", 1, 30, new BigDecimal("0.0500"), "DEVENGA", u30));
        when(consultaParametrizacionService.clasificarDiasMora(91, FECHA))
                .thenReturn(new TramoClasificacion("LITIGIO_91_180", 91, 180, new BigDecimal("0.6000"), "CUENTAS_ORDEN", u91));
        when(consultaParametrizacionService.clasificarDiasMora(181, FECHA))
                .thenReturn(new TramoClasificacion("CASTIGADA", 181, null, new BigDecimal("1.0000"), "NO_DEVENGA", u181));
        when(clasificacionSaludRepository.findByExpedienteIdExpedienteSaludAndFechaNegocio(any(), any()))
                .thenReturn(Optional.empty());
        when(casoCastigoRepository.findByExpedienteIdExpedienteSaludAndFechaNegocio(3, FECHA))
                .thenReturn(Optional.empty());

        ResultadoClasificacionCartera resultado = service.clasificarCartera(
                FECHA,
                List.of(
                        new EntradaClasificacionOperacion(101, 30, new BigDecimal("1500.00")),
                        new EntradaClasificacionOperacion(102, 91, new BigDecimal("2500.00")),
                        new EntradaClasificacionOperacion(103, 181, new BigDecimal("3500.00"))),
                "EOD");

        assertThat(resultado.operacionesProcesadas()).isEqualTo(3);
        assertThat(resultado.cambiosEstado()).isEqualTo(2);
        assertThat(resultado.casosCastigoPropuestos()).isEqualTo(1);
        assertThat(resultado.detalles().get(0).estadoNuevo()).isEqualTo("EN_MORA");
        assertThat(resultado.detalles().get(1).estadoNuevo()).isEqualTo("EN_LITIGIO");
        assertThat(resultado.detalles().get(2).estadoNuevo()).isEqualTo("CASTIGADO");
        assertThat(resultado.detalles().get(2).candidataCastigo()).isTrue();
        assertThat(e181.getUuidVersionTramo()).isEqualTo(u181);
        verify(casoCastigoRepository).save(any(CasoCastigo.class));
    }

    @Test
    void confirmaCastigoYRegularizaExpedienteEnMora() {
        ExpedienteSalud enLitigio = expediente(1, 1001, 182, EstadoExpedienteSalud.EN_LITIGIO);
        CasoCastigo caso = new CasoCastigo(10);
        caso.setExpediente(enLitigio);
        caso.setFechaNegocio(FECHA);
        caso.setDiasMora(182);
        caso.setSaldoCastigado(new BigDecimal("2000.00"));
        caso.setProvisionExigida(new BigDecimal("2000.00"));
        caso.setEstado(EstadoCasoCastigo.PROPUESTO);

        when(casoCastigoRepository.findById(10)).thenReturn(Optional.of(caso));

        RespuestaCasoCastigo confirmado = service.confirmarCastigo(10, "ANALISTA01");
        assertThat(confirmado.estado()).isEqualTo("CONFIRMADO");
        assertThat(enLitigio.getEstado()).isEqualTo(EstadoExpedienteSalud.CASTIGADO);

        RespuestaCasoCastigo idempotente = service.confirmarCastigo(10, "ANALISTA01");
        assertThat(idempotente.estado()).isEqualTo("CONFIRMADO");

        ExpedienteSalud enMora = expediente(2, 1002, 20, EstadoExpedienteSalud.EN_MORA);
        when(expedienteSaludRepository.findById(2)).thenReturn(Optional.of(enMora));
        when(expedienteSaludRepository.findById(1)).thenReturn(Optional.of(enLitigio));

        service.marcarRegularizado(2, "ANALISTA01");
        assertThat(enMora.getEstado()).isEqualTo(EstadoExpedienteSalud.REGULARIZADO);
        assertThat(enMora.getDiasMora()).isZero();

        assertThatThrownBy(() -> service.marcarRegularizado(1, "ANALISTA01"))
                .isInstanceOf(ExpedienteEstadoInvalidoException.class);
    }

    @Test
    void resumeCastigosConfirmadosYReportaNoEncontrados() {
        ExpedienteSalud exp1 = expediente(1, 1001, 185, EstadoExpedienteSalud.CASTIGADO);
        CasoCastigo c1 = new CasoCastigo(10);
        c1.setExpediente(exp1);
        c1.setSaldoCastigado(new BigDecimal("1200.50"));
        CasoCastigo c2 = new CasoCastigo(11);
        c2.setExpediente(exp1);
        c2.setSaldoCastigado(new BigDecimal("799.50"));

        when(casoCastigoRepository.findByEstadoAndFechaNegocioBetween(EstadoCasoCastigo.CONFIRMADO, FECHA.minusDays(10), FECHA))
                .thenReturn(List.of(c1, c2));

        ResumenCastigosPeriodo resumen = service.resumirCastigosConfirmados(FECHA.minusDays(10), FECHA);
        assertThat(resumen.totalConfirmados()).isEqualTo(2);
        assertThat(resumen.saldoTotalCastigado()).isEqualByComparingTo("2000.00");

        when(expedienteSaludRepository.findByIdOperacion(9999)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtenerPorOperacion(9999))
                .isInstanceOf(ExpedienteNoEncontradoException.class);

        when(casoCastigoRepository.findById(9999)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.confirmarCastigo(9999, "ANALISTA01"))
                .isInstanceOf(CasoCastigoNoEncontradoException.class);
    }

    private ExpedienteSalud expediente(Integer id, Integer idOperacion, int diasMora, EstadoExpedienteSalud estado) {
        ExpedienteSalud expediente = new ExpedienteSalud(id);
        expediente.setIdOperacion(idOperacion);
        expediente.setDiasMora(diasMora);
        expediente.setEstado(estado);
        expediente.setUltimaEvaluacion(FECHA.minusDays(1));
        expediente.setActualizadoEn(OffsetDateTime.now());
        return expediente;
    }
}
