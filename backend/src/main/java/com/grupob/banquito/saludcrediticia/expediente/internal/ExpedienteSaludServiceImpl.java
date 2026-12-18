package com.grupob.banquito.saludcrediticia.expediente.internal;

import com.grupob.banquito.saludcrediticia.expediente.EntradaClasificacionOperacion;
import com.grupob.banquito.saludcrediticia.expediente.EntradaMoraOperacion;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteEstadoInvalidoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteNoEncontradoException;
import com.grupob.banquito.saludcrediticia.expediente.ExpedienteSaludService;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoClasificacionCartera;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoClasificacionOperacion;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoMoraOperacion;
import com.grupob.banquito.saludcrediticia.expediente.ResultadoProcesoMoraDiaria;
import com.grupob.banquito.saludcrediticia.expediente.ResumenCastigosPeriodo;
import com.grupob.banquito.saludcrediticia.expediente.ResumenExpedienteSalud;
import com.grupob.banquito.saludcrediticia.integracion.ConsultaParametrizacionService;
import com.grupob.banquito.saludcrediticia.integracion.TramoClasificacion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpedienteSaludServiceImpl implements ExpedienteSaludService, GestionExpedienteService {

    private static final String CODIGO_FACTOR_MORA = "PAR-10";
    private static final String CODIGO_BASE_DIAS = "PAR-11";
    private static final int DIAS_INICIO_CUENTAS_ORDEN = 91;
    private static final int DIAS_INICIO_CASTIGO = 181;
    private static final BigDecimal CERO_ESCALA_4 = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
    private static final BigDecimal CERO_ESCALA_2 = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final ExpedienteSaludRepository expedienteSaludRepository;
    private final MoraDiariaRepository moraDiariaRepository;
    private final ClasificacionSaludRepository clasificacionSaludRepository;
    private final CasoCastigoRepository casoCastigoRepository;
    private final ConsultaParametrizacionService consultaParametrizacionService;

    public ExpedienteSaludServiceImpl(ExpedienteSaludRepository expedienteSaludRepository,
                                      MoraDiariaRepository moraDiariaRepository,
                                      ClasificacionSaludRepository clasificacionSaludRepository,
                                      CasoCastigoRepository casoCastigoRepository,
                                      ConsultaParametrizacionService consultaParametrizacionService) {
        this.expedienteSaludRepository = expedienteSaludRepository;
        this.moraDiariaRepository = moraDiariaRepository;
        this.clasificacionSaludRepository = clasificacionSaludRepository;
        this.casoCastigoRepository = casoCastigoRepository;
        this.consultaParametrizacionService = consultaParametrizacionService;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenExpedienteSalud obtenerPorOperacion(Integer idOperacion) {
        return aResumen(buscarPorOperacion(idOperacion));
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenExpedienteSalud obtenerPorId(Integer idExpedienteSalud) {
        return aResumen(buscarPorId(idExpedienteSalud));
    }

    @Override
    @Transactional
    public ResultadoProcesoMoraDiaria procesarMoraDiaria(
            LocalDate fechaNegocio,
            List<EntradaMoraOperacion> operaciones,
            String usuario) {
        if (fechaNegocio == null) {
            throw new ExpedienteEstadoInvalidoException("La fecha de negocio es obligatoria.");
        }
        if (operaciones == null || operaciones.isEmpty()) {
            return new ResultadoProcesoMoraDiaria(fechaNegocio, 0, CERO_ESCALA_4, CERO_ESCALA_4, List.of());
        }
        BigDecimal factorMora = consultaParametrizacionService.obtenerValorNumericoVigente(CODIGO_FACTOR_MORA, fechaNegocio);
        BigDecimal baseDias = consultaParametrizacionService.obtenerValorNumericoVigente(CODIGO_BASE_DIAS, fechaNegocio);
        if (factorMora == null || factorMora.compareTo(BigDecimal.ZERO) <= 0
                || baseDias == null || baseDias.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ExpedienteEstadoInvalidoException("Los parámetros de mora y base de días deben ser mayores que cero.");
        }

        String usuarioNormalizado = normalizarUsuario(usuario);
        OffsetDateTime ahora = OffsetDateTime.now();
        BigDecimal totalResultados = CERO_ESCALA_4;
        BigDecimal totalCuentasOrden = CERO_ESCALA_4;
        List<ResultadoMoraOperacion> detalles = new ArrayList<>();

        for (EntradaMoraOperacion entrada : operaciones) {
            validarEntradaMora(entrada);
            ExpedienteSalud expediente = obtenerOCrearExpedienteMora(entrada, fechaNegocio, usuarioNormalizado, ahora);
            if (expediente.estaCastigado()) {
                continue;
            }
            MoraDiaria mora = registrarOExistenteMora(expediente, entrada, fechaNegocio, factorMora, baseDias, usuarioNormalizado, ahora);
            if (Boolean.TRUE.equals(mora.getEnCuentasOrden())) {
                totalCuentasOrden = totalCuentasOrden.add(mora.getInteresMoraDia()).setScale(4, RoundingMode.HALF_UP);
            } else {
                totalResultados = totalResultados.add(mora.getInteresMoraDia()).setScale(4, RoundingMode.HALF_UP);
            }
            detalles.add(new ResultadoMoraOperacion(
                    expediente.getIdOperacion(),
                    mora.getDiasMora(),
                    mora.getInteresMoraDia(),
                    mora.getAcumulado(),
                    Boolean.TRUE.equals(mora.getEnCuentasOrden())));
        }

        return new ResultadoProcesoMoraDiaria(
                fechaNegocio,
                detalles.size(),
                totalResultados,
                totalCuentasOrden,
                List.copyOf(detalles));
    }

    @Override
    @Transactional
    public ResultadoClasificacionCartera clasificarCartera(
            LocalDate fechaNegocio,
            List<EntradaClasificacionOperacion> operaciones,
            String usuario) {
        if (fechaNegocio == null) {
            throw new ExpedienteEstadoInvalidoException("La fecha de negocio es obligatoria.");
        }
        if (operaciones == null || operaciones.isEmpty()) {
            return new ResultadoClasificacionCartera(fechaNegocio, 0, 0, 0, List.of());
        }

        String usuarioNormalizado = normalizarUsuario(usuario);
        OffsetDateTime ahora = OffsetDateTime.now();
        int cambiosEstado = 0;
        int casosCastigoPropuestos = 0;
        List<ResultadoClasificacionOperacion> detalles = new ArrayList<>();

        for (EntradaClasificacionOperacion entrada : operaciones) {
            validarEntradaClasificacion(entrada);
            TramoClasificacion tramo = consultaParametrizacionService.clasificarDiasMora(entrada.diasMora(), fechaNegocio);
            Optional<ExpedienteSalud> existenteOpt = expedienteSaludRepository.findByIdOperacion(entrada.idOperacion());
            String estadoAnterior = existenteOpt.map(exp -> exp.getEstado().name()).orElse("");

            ExpedienteSalud expediente = existenteOpt.orElseGet(() -> {
                ExpedienteSalud nuevo = new ExpedienteSalud();
                nuevo.setIdOperacion(entrada.idOperacion());
                nuevo.setUsuarioCreacion(usuarioNormalizado);
                nuevo.setFechaCreacion(ahora);
                return nuevo;
            });

            EstadoExpedienteSalud estadoNuevo = expediente.estaCastigado()
                    ? EstadoExpedienteSalud.CASTIGADO
                    : determinarEstadoPorDias(entrada.diasMora());

            expediente.setDiasMora(entrada.diasMora());
            expediente.setTramoCodigo(tramo.codigo());
            expediente.setUuidVersionTramo(tramo.uuidVersionTramo());
            expediente.setEstado(estadoNuevo);
            expediente.setUltimaEvaluacion(fechaNegocio);
            expediente.setActualizadoEn(ahora);
            if (expediente.getIdExpedienteSalud() != null) {
                expediente.setUsuarioModificacion(usuarioNormalizado);
                expediente.setFechaModificacion(ahora);
            }
            expediente = expedienteSaludRepository.save(expediente);

            guardarClasificacionDiaria(expediente, fechaNegocio, entrada.diasMora(), tramo, usuarioNormalizado, ahora);

            boolean candidataCastigo = entrada.diasMora() >= DIAS_INICIO_CASTIGO;
            if (candidataCastigo && registrarCasoCastigoSiNoExiste(expediente, fechaNegocio, entrada, usuarioNormalizado, ahora)) {
                casosCastigoPropuestos++;
            }
            if (!estadoAnterior.equals(estadoNuevo.name())) {
                cambiosEstado++;
            }
            detalles.add(new ResultadoClasificacionOperacion(
                    expediente.getIdOperacion(),
                    entrada.diasMora(),
                    estadoAnterior,
                    estadoNuevo.name(),
                    tramo.codigo(),
                    tramo.porcentajeProvision(),
                    tramo.uuidVersionTramo(),
                    candidataCastigo));
        }

        return new ResultadoClasificacionCartera(
                fechaNegocio,
                detalles.size(),
                cambiosEstado,
                casosCastigoPropuestos,
                List.copyOf(detalles));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenExpedienteSalud> listarClasificacionesPorFecha(LocalDate fechaNegocio) {
        if (fechaNegocio == null) {
            throw new ExpedienteEstadoInvalidoException("La fecha de negocio es obligatoria.");
        }
        return expedienteSaludRepository.findByUltimaEvaluacionOrderByIdOperacionAsc(fechaNegocio).stream()
                .map(this::aResumen)
                .toList();
    }

    @Override
    @Transactional
    public void marcarRegularizado(Integer idExpedienteSalud, String usuario) {
        ExpedienteSalud expediente = buscarPorId(idExpedienteSalud);
        if (expediente.estaCastigado()) {
            throw new ExpedienteEstadoInvalidoException("Una operación castigada no puede pasar a estado REGULARIZADO.");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        expediente.setEstado(EstadoExpedienteSalud.REGULARIZADO);
        expediente.setDiasMora(0);
        expediente.setActualizadoEn(ahora);
        expediente.setUsuarioModificacion(normalizarUsuario(usuario));
        expediente.setFechaModificacion(ahora);
        expedienteSaludRepository.save(expediente);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenCastigosPeriodo resumirCastigosConfirmados(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde == null || fechaHasta == null || fechaDesde.isAfter(fechaHasta)) {
            throw new ExpedienteEstadoInvalidoException("El rango de fechas para resumir castigos no es válido.");
        }
        List<CasoCastigo> confirmados = casoCastigoRepository.findByEstadoAndFechaNegocioBetween(
                EstadoCasoCastigo.CONFIRMADO, fechaDesde, fechaHasta);
        BigDecimal saldoTotal = confirmados.stream()
                .map(CasoCastigo::getSaldoCastigado)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new ResumenCastigosPeriodo(confirmados.size(), saldoTotal);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespuestaExpedienteSalud> consultarExpedientes(
            EstadoExpedienteSalud estado,
            String tramoCodigo,
            Pageable paginacion) {
        String tramo = tramoCodigo == null || tramoCodigo.isBlank() ? null : tramoCodigo.trim();
        Page<ExpedienteSalud> pagina;
        if (estado != null && tramo != null) {
            pagina = expedienteSaludRepository.findByEstadoAndTramoCodigo(estado, tramo, paginacion);
        } else if (estado != null) {
            pagina = expedienteSaludRepository.findByEstado(estado, paginacion);
        } else if (tramo != null) {
            pagina = expedienteSaludRepository.findByTramoCodigo(tramo, paginacion);
        } else {
            pagina = expedienteSaludRepository.findAll(paginacion);
        }
        return pagina.map(RespuestaExpedienteSalud::desde);
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaDetalleExpediente consultarDetallePorOperacion(Integer idOperacion) {
        ExpedienteSalud expediente = buscarPorOperacion(idOperacion);
        List<RespuestaMoraDiaria> moras = moraDiariaRepository
                .findTop30ByExpedienteIdExpedienteSaludOrderByFechaMoraDesc(expediente.getIdExpedienteSalud())
                .stream()
                .map(RespuestaMoraDiaria::desde)
                .toList();
        List<RespuestaClasificacionSalud> clasificaciones = clasificacionSaludRepository
                .findTop30ByExpedienteIdExpedienteSaludOrderByFechaNegocioDesc(expediente.getIdExpedienteSalud())
                .stream()
                .map(RespuestaClasificacionSalud::desde)
                .toList();
        return new RespuestaDetalleExpediente(RespuestaExpedienteSalud.desde(expediente), moras, clasificaciones);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespuestaCasoCastigo> consultarCasosCastigo(EstadoCasoCastigo estado, Pageable paginacion) {
        Page<CasoCastigo> pagina = estado != null
                ? casoCastigoRepository.findByEstado(estado, paginacion)
                : casoCastigoRepository.findAll(paginacion);
        return pagina.map(RespuestaCasoCastigo::desde);
    }

    @Override
    @Transactional
    public RespuestaCasoCastigo confirmarCastigo(Integer idCasoCastigo, String usuario) {
        CasoCastigo caso = casoCastigoRepository.findById(idCasoCastigo)
                .orElseThrow(() -> new CasoCastigoNoEncontradoException("No existe el caso de castigo " + idCasoCastigo + "."));
        if (caso.getEstado() == EstadoCasoCastigo.CONFIRMADO) {
            return RespuestaCasoCastigo.desde(caso);
        }
        if (caso.getEstado() == EstadoCasoCastigo.ERROR) {
            throw new ExpedienteEstadoInvalidoException("Un caso de castigo en estado ERROR no puede confirmarse directamente.");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        String usuarioNormalizado = normalizarUsuario(usuario);
        caso.setEstado(EstadoCasoCastigo.CONFIRMADO);
        caso.setUsuarioModificacion(usuarioNormalizado);
        caso.setFechaModificacion(ahora);
        casoCastigoRepository.save(caso);

        ExpedienteSalud expediente = caso.getExpediente();
        if (!expediente.estaCastigado()) {
            expediente.setEstado(EstadoExpedienteSalud.CASTIGADO);
            expediente.setActualizadoEn(ahora);
            expediente.setUsuarioModificacion(usuarioNormalizado);
            expediente.setFechaModificacion(ahora);
            expedienteSaludRepository.save(expediente);
        }
        return RespuestaCasoCastigo.desde(caso);
    }

    private ExpedienteSalud buscarPorOperacion(Integer idOperacion) {
        if (idOperacion == null) {
            throw new ExpedienteEstadoInvalidoException("El identificador de operación es obligatorio.");
        }
        return expedienteSaludRepository.findByIdOperacion(idOperacion)
                .orElseThrow(() -> new ExpedienteNoEncontradoException(
                        "No existe expediente de salud para la operación " + idOperacion + "."));
    }

    private ExpedienteSalud buscarPorId(Integer idExpedienteSalud) {
        if (idExpedienteSalud == null) {
            throw new ExpedienteEstadoInvalidoException("El identificador de expediente es obligatorio.");
        }
        return expedienteSaludRepository.findById(idExpedienteSalud)
                .orElseThrow(() -> new ExpedienteNoEncontradoException(
                        "No existe el expediente de salud " + idExpedienteSalud + "."));
    }

    private void validarEntradaMora(EntradaMoraOperacion entrada) {
        if (entrada == null || entrada.idOperacion() == null || entrada.diasMora() < 1
                || entrada.capitalVencido() == null || entrada.capitalVencido().compareTo(BigDecimal.ZERO) <= 0
                || entrada.tasaNominal() == null || entrada.tasaNominal().compareTo(BigDecimal.ZERO) < 0) {
            throw new ExpedienteEstadoInvalidoException("Datos inválidos para el cálculo de mora diaria.");
        }
    }

    private void validarEntradaClasificacion(EntradaClasificacionOperacion entrada) {
        if (entrada == null || entrada.idOperacion() == null || entrada.diasMora() < 0
                || entrada.saldoCapital() == null || entrada.saldoCapital().compareTo(BigDecimal.ZERO) < 0) {
            throw new ExpedienteEstadoInvalidoException("Datos inválidos para la clasificación de cartera.");
        }
    }

    private ExpedienteSalud obtenerOCrearExpedienteMora(
            EntradaMoraOperacion entrada,
            LocalDate fechaNegocio,
            String usuario,
            OffsetDateTime ahora) {
        return expedienteSaludRepository.findByIdOperacion(entrada.idOperacion())
                .orElseGet(() -> {
                    ExpedienteSalud nuevo = new ExpedienteSalud();
                    nuevo.setIdOperacion(entrada.idOperacion());
                    nuevo.setDiasMora(entrada.diasMora());
                    nuevo.setTramoCodigo(null);
                    nuevo.setUuidVersionTramo(null);
                    nuevo.setEstado(determinarEstadoPorDias(entrada.diasMora()));
                    nuevo.setUltimaEvaluacion(fechaNegocio);
                    nuevo.setActualizadoEn(ahora);
                    nuevo.setUsuarioCreacion(usuario);
                    nuevo.setFechaCreacion(ahora);
                    return expedienteSaludRepository.save(nuevo);
                });
    }

    private MoraDiaria registrarOExistenteMora(
            ExpedienteSalud expediente,
            EntradaMoraOperacion entrada,
            LocalDate fechaNegocio,
            BigDecimal factorMora,
            BigDecimal baseDias,
            String usuario,
            OffsetDateTime ahora) {
        Optional<MoraDiaria> existente = moraDiariaRepository.findByExpedienteIdExpedienteSaludAndFechaMora(
                expediente.getIdExpedienteSalud(), fechaNegocio);
        if (existente.isPresent()) {
            return existente.get();
        }
        BigDecimal capitalVencido = entrada.capitalVencido().setScale(2, RoundingMode.HALF_UP);
        BigDecimal tasaMoraAnual = entrada.tasaNominal().multiply(factorMora);
        BigDecimal interesMoraDia = capitalVencido.multiply(tasaMoraAnual)
                .divide(baseDias, 4, RoundingMode.HALF_UP);
        BigDecimal acumuladoPrevio = moraDiariaRepository
                .findFirstByExpedienteIdExpedienteSaludAndFechaMoraBeforeOrderByFechaMoraDesc(
                        expediente.getIdExpedienteSalud(), fechaNegocio)
                .map(MoraDiaria::getAcumulado)
                .orElse(CERO_ESCALA_4);
        BigDecimal acumulado = acumuladoPrevio.add(interesMoraDia).setScale(4, RoundingMode.HALF_UP);
        boolean enCuentasOrden = entrada.diasMora() >= DIAS_INICIO_CUENTAS_ORDEN;

        MoraDiaria mora = new MoraDiaria();
        mora.setExpediente(expediente);
        mora.setFechaMora(fechaNegocio);
        mora.setDiasMora(entrada.diasMora());
        mora.setCapitalVencido(capitalVencido);
        mora.setInteresMoraDia(interesMoraDia);
        mora.setAcumulado(acumulado);
        mora.setEnCuentasOrden(enCuentasOrden);
        mora.setUsuarioCreacion(usuario);
        mora.setFechaCreacion(ahora);
        return moraDiariaRepository.save(mora);
    }

    private void guardarClasificacionDiaria(
            ExpedienteSalud expediente,
            LocalDate fechaNegocio,
            int diasMora,
            TramoClasificacion tramo,
            String usuario,
            OffsetDateTime ahora) {
        Optional<ClasificacionSalud> existente = clasificacionSaludRepository
                .findByExpedienteIdExpedienteSaludAndFechaNegocio(expediente.getIdExpedienteSalud(), fechaNegocio);
        if (existente.isPresent()) {
            ClasificacionSalud clasificacion = existente.get();
            clasificacion.setDiasMora(diasMora);
            clasificacion.setUuidVersionTramo(tramo.uuidVersionTramo());
            clasificacion.setUsuarioModificacion(usuario);
            clasificacion.setFechaModificacion(ahora);
            clasificacionSaludRepository.save(clasificacion);
            return;
        }
        ClasificacionSalud clasificacion = new ClasificacionSalud();
        clasificacion.setExpediente(expediente);
        clasificacion.setFechaNegocio(fechaNegocio);
        clasificacion.setDiasMora(diasMora);
        clasificacion.setUuidVersionTramo(tramo.uuidVersionTramo());
        clasificacion.setUsuarioCreacion(usuario);
        clasificacion.setFechaCreacion(ahora);
        clasificacionSaludRepository.save(clasificacion);
    }

    private boolean registrarCasoCastigoSiNoExiste(
            ExpedienteSalud expediente,
            LocalDate fechaNegocio,
            EntradaClasificacionOperacion entrada,
            String usuario,
            OffsetDateTime ahora) {
        Optional<CasoCastigo> existente = casoCastigoRepository
                .findByExpedienteIdExpedienteSaludAndFechaNegocio(expediente.getIdExpedienteSalud(), fechaNegocio);
        if (existente.isPresent()) {
            return false;
        }
        BigDecimal saldoCastigado = entrada.saldoCapital().setScale(2, RoundingMode.HALF_UP);
        CasoCastigo caso = new CasoCastigo();
        caso.setExpediente(expediente);
        caso.setFechaNegocio(fechaNegocio);
        caso.setDiasMora(entrada.diasMora());
        caso.setSaldoCastigado(saldoCastigado);
        caso.setProvisionExigida(saldoCastigado);
        caso.setEstado(EstadoCasoCastigo.PROPUESTO);
        caso.setUsuarioCreacion(usuario);
        caso.setFechaCreacion(ahora);
        casoCastigoRepository.save(caso);
        return true;
    }

    private EstadoExpedienteSalud determinarEstadoPorDias(int diasMora) {
        if (diasMora == 0) {
            return EstadoExpedienteSalud.AL_DIA;
        }
        if (diasMora < DIAS_INICIO_CUENTAS_ORDEN) {
            return EstadoExpedienteSalud.EN_MORA;
        }
        if (diasMora < DIAS_INICIO_CASTIGO) {
            return EstadoExpedienteSalud.EN_LITIGIO;
        }
        return EstadoExpedienteSalud.CASTIGADO;
    }

    private String normalizarUsuario(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            return "SISTEMA";
        }
        return usuario.trim();
    }

    private ResumenExpedienteSalud aResumen(ExpedienteSalud expediente) {
        return new ResumenExpedienteSalud(
                expediente.getIdExpedienteSalud(),
                expediente.getIdOperacion(),
                expediente.getDiasMora(),
                expediente.getTramoCodigo(),
                expediente.getEstado().name(),
                expediente.getUltimaEvaluacion(),
                expediente.getUuidVersionTramo());
    }
}
