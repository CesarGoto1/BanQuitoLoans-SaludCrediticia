package com.grupob.banquito.saludcrediticia.solucion.internal;

import com.grupob.banquito.gestioncartera.grpc.CuotaVencida;
import com.grupob.banquito.gestioncartera.grpc.Operacion;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteSaludService;
import com.grupob.banquito.saludcrediticia.expediente.ResumenExpedienteSalud;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.solucion.ConsultaSolucionesSalud;
import com.grupob.banquito.saludcrediticia.solucion.ResumenSolucionesSalud;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SolucionSaludService implements ConsultaSolucionesSalud {

    private static final String PORCENTAJE_MINIMO_REFINANCIAMIENTO = "PAR-19";
    private static final String GRACIA_MAXIMA_REESTRUCTURACION = "PAR-20";

    private final CarteraSolucionesCliente cartera;
    private final ExpedienteSaludService expedientes;
    private final ConsultaParametrizacionService parametros;
    private final RefinanciamientoRepository refinanciamientos;
    private final ReestructuracionRepository reestructuraciones;

    SolucionSaludService(CarteraSolucionesCliente cartera, ExpedienteSaludService expedientes,
            ConsultaParametrizacionService parametros, RefinanciamientoRepository refinanciamientos,
            ReestructuracionRepository reestructuraciones) {
        this.cartera = cartera;
        this.expedientes = expedientes;
        this.parametros = parametros;
        this.refinanciamientos = refinanciamientos;
        this.reestructuraciones = reestructuraciones;
    }

    @Transactional(readOnly = true)
    public SimulacionRefinanciamiento simularRefinanciamiento(Integer idOperacion, LocalDate fecha, String usuario) {
        Operacion operacion = cartera.obtener(idOperacion, usuario);
        BigDecimal deudaMora = deudaMora(cartera.cuotasVencidas(idOperacion, fecha, usuario));
        BigDecimal porcentaje = parametros.obtenerValorNumericoVigente(PORCENTAJE_MINIMO_REFINANCIAMIENTO, fecha);
        return new SimulacionRefinanciamiento(idOperacion, operacion.getNumeroOperacion(), operacion.getEstadoCartera(),
                operacion.getDiasMora(), new BigDecimal(operacion.getSaldoCapital()), deudaMora, porcentaje,
                deudaMora.multiply(porcentaje).setScale(2, RoundingMode.UP));
    }

    @Transactional
    public RespuestaRefinanciamiento refinanciar(Integer idOperacion, PeticionRefinanciamiento peticion, LocalDate fecha, String usuario) {
        ResumenExpedienteSalud expediente = expedientes.obtenerPorOperacion(idOperacion);
        if ("CASTIGADO".equals(expediente.estado())) {
            throw new SolucionNoPermitidaException("Una operación castigada no se puede refinanciar.");
        }
        SimulacionRefinanciamiento simulacion = simularRefinanciamiento(idOperacion, fecha, usuario);
        if (simulacion.deudaMora().signum() <= 0) {
            throw new SolucionNoPermitidaException("La operación no tiene deuda en mora: no aplica refinanciamiento.");
        }
        if (peticion.pagoInicial().compareTo(simulacion.pagoInicialMinimo()) < 0) {
            throw new SolucionNoPermitidaException("El pago inicial debe ser al menos " + simulacion.pagoInicialMinimo()
                    + " (" + simulacion.porcentajeMinimo().movePointRight(2).stripTrailingZeros().toPlainString()
                    + " % de la deuda en mora de " + simulacion.deudaMora() + ").");
        }
        UUID uuidPago = UUID.nameUUIDFromBytes(("REFINANCIAMIENTO-PAGO-" + idOperacion).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        cartera.aplicarPagoInicial(uuidPago, idOperacion, peticion.pagoInicial(), fecha, usuario);
        Operacion nueva = cartera.refinanciar(idOperacion, peticion.plazoMeses(), fecha, usuario);
        OffsetDateTime ahora = OffsetDateTime.now();
        Refinanciamiento registro = refinanciamientos.save(new Refinanciamiento(expediente.idExpedienteSalud(), idOperacion,
                simulacion.deudaMora(), peticion.pagoInicial(), simulacion.porcentajeMinimo(), uuidPago, nueva.getIdSolicitud(),
                nueva.getIdOperacion(), usuario, ahora));
        expedientes.marcarRegularizado(expediente.idExpedienteSalud(), usuario);
        return new RespuestaRefinanciamiento(registro.getIdRefinanciamiento(), idOperacion, simulacion.numeroOperacion(),
                nueva.getIdOperacion(), nueva.getNumeroOperacion(), simulacion.deudaMora(), peticion.pagoInicial(),
                new BigDecimal(nueva.getMontoAprobado()), nueva.getPlazoMeses(), registro.getEstado());
    }

    @Transactional
    public RespuestaReestructuracion reestructurar(Integer idOperacion, PeticionReestructuracion peticion, LocalDate fecha,
            String usuario) {
        ResumenExpedienteSalud expediente = expedientes.obtenerPorOperacion(idOperacion);
        if ("CASTIGADO".equals(expediente.estado())) {
            throw new SolucionNoPermitidaException("Una operación castigada no se puede reestructurar.");
        }
        int graciaMaxima = parametros.obtenerValorNumericoVigente(GRACIA_MAXIMA_REESTRUCTURACION, fecha).intValue();
        if (peticion.graciaParcialMeses() < 0 || peticion.graciaParcialMeses() > graciaMaxima) {
            throw new SolucionNoPermitidaException("La gracia parcial debe estar entre 0 y " + graciaMaxima + " meses.");
        }
        Operacion anterior = cartera.obtener(idOperacion, usuario);
        Operacion actualizada = cartera.reestructurar(idOperacion, peticion.plazoRestante(), peticion.graciaParcialMeses(),
                peticion.motivo(), fecha, usuario);
        Reestructuracion registro = reestructuraciones.save(new Reestructuracion(expediente.idExpedienteSalud(), idOperacion,
                anterior.getPlazoMeses(), actualizada.getPlazoMeses(), peticion.graciaParcialMeses(), peticion.motivo(), usuario,
                OffsetDateTime.now()));
        expedientes.marcarRegularizado(expediente.idExpedienteSalud(), usuario);
        return new RespuestaReestructuracion(registro.getIdReestructuracion(), idOperacion, actualizada.getNumeroOperacion(),
                anterior.getPlazoMeses(), actualizada.getPlazoMeses(), peticion.graciaParcialMeses(),
                new BigDecimal(actualizada.getSaldoCapital()), registro.getEstado());
    }

    @Transactional(readOnly = true)
    public List<Refinanciamiento> ultimosRefinanciamientos() {
        return refinanciamientos.findTop50ByOrderByIdRefinanciamientoDesc();
    }

    @Transactional(readOnly = true)
    public List<Reestructuracion> ultimasReestructuraciones() {
        return reestructuraciones.findTop50ByOrderByIdReestructuracionDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenSolucionesSalud resumir(LocalDate fechaDesde, LocalDate fechaHasta) {
        OffsetDateTime desde = fechaDesde.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime hasta = fechaHasta.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        return new ResumenSolucionesSalud(
                refinanciamientos.countByEstadoAndRegistradoEnGreaterThanEqualAndRegistradoEnLessThan("FINALIZADO", desde, hasta),
                reestructuraciones.countByEstadoAndSolicitadoEnGreaterThanEqualAndSolicitadoEnLessThan("APLICADA", desde, hasta));
    }

    private BigDecimal deudaMora(List<CuotaVencida> cuotas) {
        return cuotas.stream()
                .map(cuota -> new BigDecimal(cuota.getCapitalPendiente())
                        .add(new BigDecimal(cuota.getInteresPendiente()))
                        .add(new BigDecimal(cuota.getSeguroPendiente()))
                        .add(new BigDecimal(cuota.getMoraAcumulada()).subtract(new BigDecimal(cuota.getMoraPagada())).max(BigDecimal.ZERO)))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
