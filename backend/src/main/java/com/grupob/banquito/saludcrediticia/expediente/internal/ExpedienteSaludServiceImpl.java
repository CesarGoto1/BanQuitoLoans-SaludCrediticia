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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private static final int TAMANO_BLOQUE = 5000;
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

        operaciones.forEach(this::validarEntradaMora);
        Map<Integer, ExpedienteSalud> expedientes = cargarExpedientes(operaciones.stream().map(EntradaMoraOperacion::idOperacion).toList());
        List<ExpedienteSalud> expedientesNuevos = new ArrayList<>();
        for (EntradaMoraOperacion entrada : operaciones) {
            if (!expedientes.containsKey(entrada.idOperacion())) {
                ExpedienteSalud nuevo = nuevoExpedienteMora(entrada, fechaNegocio, usuarioNormalizado, ahora);
                expedientes.put(entrada.idOperacion(), nuevo);
                expedientesNuevos.add(nuevo);
            }
        }
        if (!expedientesNuevos.isEmpty()) {
            for (ExpedienteSalud guardado : expedienteSaludRepository.saveAll(expedientesNuevos)) {
                expedientes.put(guardado.getIdOperacion(), guardado);
            }
        }
        Map<Integer, MoraDiaria> morasDelDia = new HashMap<>();
        for (MoraDiaria existente : moraDiariaRepository.findByFechaMora(fechaNegocio)) {
            morasDelDia.put(existente.getExpediente().getIdExpedienteSalud(), existente);
        }
        Map<Integer, BigDecimal> acumuladosPrevios = new HashMap<>();
        for (Object[] fila : moraDiariaRepository.listarUltimoAcumuladoAntesDe(fechaNegocio)) {
            acumuladosPrevios.put((Integer) fila[0], (BigDecimal) fila[1]);
        }
        List<MoraDiaria> morasNuevas = new ArrayList<>();

        for (EntradaMoraOperacion entrada : operaciones) {
            ExpedienteSalud expediente = expedientes.get(entrada.idOperacion());
            if (expediente.estaCastigado()) {
                continue;
            }
            MoraDiaria mora = morasDelDia.get(expediente.getIdExpedienteSalud());
            if (mora == null) {
                mora = nuevaMora(expediente, entrada, fechaNegocio, factorMora, baseDias,
                        acumuladosPrevios.getOrDefault(expediente.getIdExpedienteSalud(), CERO_ESCALA_4), usuarioNormalizado, ahora);
                morasDelDia.put(expediente.getIdExpedienteSalud(), mora);
                morasNuevas.add(mora);
            }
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
        moraDiariaRepository.saveAll(morasNuevas);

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

        operaciones.forEach(this::validarEntradaClasificacion);
        Map<Integer, TramoClasificacion> tramos = new HashMap<>();
        Map<Integer, ExpedienteSalud> expedientes = cargarExpedientes(
                operaciones.stream().map(EntradaClasificacionOperacion::idOperacion).toList());
        Map<Integer, ClasificacionSalud> clasificacionesDelDia = new HashMap<>();
        for (ClasificacionSalud existente : clasificacionSaludRepository.findByFechaNegocioOrderByIdClasificacionSaludAsc(fechaNegocio)) {
            clasificacionesDelDia.put(existente.getExpediente().getIdExpedienteSalud(), existente);
        }
        Set<Integer> expedientesConCaso = new HashSet<>();
        for (CasoCastigo caso : casoCastigoRepository.findByFechaNegocio(fechaNegocio)) {
            expedientesConCaso.add(caso.getExpediente().getIdExpedienteSalud());
        }
        List<ExpedienteSalud> expedientesNuevos = new ArrayList<>();
        List<ClasificacionSalud> clasificacionesPorGuardar = new ArrayList<>();
        List<CasoCastigo> casosNuevos = new ArrayList<>();
        List<EntradaClasificacionOperacion> entradasDeNuevos = new ArrayList<>();
        List<TramoClasificacion> tramosDeNuevos = new ArrayList<>();

        for (EntradaClasificacionOperacion entrada : operaciones) {
            TramoClasificacion tramo = tramos.computeIfAbsent(entrada.diasMora(),
                    dias -> consultaParametrizacionService.clasificarDiasMora(dias, fechaNegocio));
            ExpedienteSalud existente = expedientes.get(entrada.idOperacion());
            String estadoAnterior = existente == null ? "" : existente.getEstado().name();

            ExpedienteSalud expediente = existente;
            if (expediente == null) {
                expediente = new ExpedienteSalud();
                expediente.setIdOperacion(entrada.idOperacion());
                expediente.setUsuarioCreacion(usuarioNormalizado);
                expediente.setFechaCreacion(ahora);
                expedientes.put(entrada.idOperacion(), expediente);
            }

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
            boolean candidataCastigo = entrada.diasMora() >= DIAS_INICIO_CASTIGO;
            if (expediente.getIdExpedienteSalud() == null) {
                if (!expedientesNuevos.contains(expediente)) {
                    expedientesNuevos.add(expediente);
                }
                entradasDeNuevos.add(entrada);
                tramosDeNuevos.add(tramo);
            } else {
                clasificacionesPorGuardar.add(prepararClasificacionDiaria(clasificacionesDelDia, expediente, fechaNegocio,
                        entrada.diasMora(), tramo, usuarioNormalizado, ahora));
                if (candidataCastigo && expedientesConCaso.add(expediente.getIdExpedienteSalud())) {
                    casosNuevos.add(nuevoCasoCastigo(expediente, fechaNegocio, entrada, usuarioNormalizado, ahora));
                    casosCastigoPropuestos++;
                }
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
        if (!expedientesNuevos.isEmpty()) {
            Map<Integer, ExpedienteSalud> guardados = new HashMap<>();
            for (ExpedienteSalud guardado : expedienteSaludRepository.saveAll(expedientesNuevos)) {
                guardados.put(guardado.getIdOperacion(), guardado);
            }
            for (int i = 0; i < entradasDeNuevos.size(); i++) {
                EntradaClasificacionOperacion entrada = entradasDeNuevos.get(i);
                ExpedienteSalud expediente = guardados.get(entrada.idOperacion());
                clasificacionesPorGuardar.add(prepararClasificacionDiaria(clasificacionesDelDia, expediente, fechaNegocio,
                        entrada.diasMora(), tramosDeNuevos.get(i), usuarioNormalizado, ahora));
                if (entrada.diasMora() >= DIAS_INICIO_CASTIGO && expedientesConCaso.add(expediente.getIdExpedienteSalud())) {
                    casosNuevos.add(nuevoCasoCastigo(expediente, fechaNegocio, entrada, usuarioNormalizado, ahora));
                    casosCastigoPropuestos++;
                }
            }
        }
        clasificacionSaludRepository.saveAll(clasificacionesPorGuardar);
        casoCastigoRepository.saveAll(casosNuevos);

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

    private Map<Integer, ExpedienteSalud> cargarExpedientes(List<Integer> idsOperacion) {
        List<Integer> ids = new ArrayList<>(new LinkedHashSet<>(idsOperacion));
        Map<Integer, ExpedienteSalud> expedientes = new HashMap<>();
        for (int desde = 0; desde < ids.size(); desde += TAMANO_BLOQUE) {
            List<Integer> bloque = ids.subList(desde, Math.min(desde + TAMANO_BLOQUE, ids.size()));
            for (ExpedienteSalud expediente : expedienteSaludRepository.findByIdOperacionIn(bloque)) {
                expedientes.put(expediente.getIdOperacion(), expediente);
            }
        }
        return expedientes;
    }

    private ExpedienteSalud nuevoExpedienteMora(
            EntradaMoraOperacion entrada,
            LocalDate fechaNegocio,
            String usuario,
            OffsetDateTime ahora) {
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
        return nuevo;
    }

    private MoraDiaria nuevaMora(
            ExpedienteSalud expediente,
            EntradaMoraOperacion entrada,
            LocalDate fechaNegocio,
            BigDecimal factorMora,
            BigDecimal baseDias,
            BigDecimal acumuladoPrevio,
            String usuario,
            OffsetDateTime ahora) {
        BigDecimal capitalVencido = entrada.capitalVencido().setScale(2, RoundingMode.HALF_UP);
        BigDecimal tasaMoraAnual = entrada.tasaNominal().multiply(factorMora);
        BigDecimal interesMoraDia = capitalVencido.multiply(tasaMoraAnual)
                .divide(baseDias, 4, RoundingMode.HALF_UP);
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
        return mora;
    }

    private ClasificacionSalud prepararClasificacionDiaria(
            Map<Integer, ClasificacionSalud> clasificacionesDelDia,
            ExpedienteSalud expediente,
            LocalDate fechaNegocio,
            int diasMora,
            TramoClasificacion tramo,
            String usuario,
            OffsetDateTime ahora) {
        ClasificacionSalud existente = clasificacionesDelDia.get(expediente.getIdExpedienteSalud());
        if (existente != null) {
            existente.setDiasMora(diasMora);
            existente.setUuidVersionTramo(tramo.uuidVersionTramo());
            existente.setUsuarioModificacion(usuario);
            existente.setFechaModificacion(ahora);
            return existente;
        }
        ClasificacionSalud clasificacion = new ClasificacionSalud();
        clasificacion.setExpediente(expediente);
        clasificacion.setFechaNegocio(fechaNegocio);
        clasificacion.setDiasMora(diasMora);
        clasificacion.setUuidVersionTramo(tramo.uuidVersionTramo());
        clasificacion.setUsuarioCreacion(usuario);
        clasificacion.setFechaCreacion(ahora);
        clasificacionesDelDia.put(expediente.getIdExpedienteSalud(), clasificacion);
        return clasificacion;
    }

    private CasoCastigo nuevoCasoCastigo(
            ExpedienteSalud expediente,
            LocalDate fechaNegocio,
            EntradaClasificacionOperacion entrada,
            String usuario,
            OffsetDateTime ahora) {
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
        return caso;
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
