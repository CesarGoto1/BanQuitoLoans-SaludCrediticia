package com.grupob.banquito.saludcrediticia.solucion.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "refinanciamientos", schema = "salud")
public class Refinanciamiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRefinanciamiento")
    private Integer idRefinanciamiento;
    @Column(name = "idExpediente", updatable = false)
    private Integer idExpediente;
    @Column(name = "idOperacionOriginal", updatable = false)
    private Integer idOperacionOriginal;
    @Column(name = "idSolicitudNueva")
    private Integer idSolicitudNueva;
    @Column(name = "idOperacionNueva")
    private Integer idOperacionNueva;
    @Column(name = "deudaMora")
    private BigDecimal deudaMora;
    @Column(name = "pagoInicial")
    private BigDecimal pagoInicial;
    @Column(name = "reglaPorcentajeMinimo")
    private BigDecimal reglaPorcentajeMinimo;
    @Column(name = "estado")
    private String estado;
    @Column(name = "registradoEn", updatable = false)
    private OffsetDateTime registradoEn;
    @Column(name = "uuidProceso", updatable = false)
    private UUID uuidProceso;
    @Column(name = "uuidPagoInicial")
    private UUID uuidPagoInicial;
    @Column(name = "pagoConfirmadoEn")
    private OffsetDateTime pagoConfirmadoEn;
    @Column(name = "claveNuevaFormalizacion")
    private String claveNuevaFormalizacion;
    @Column(name = "versionIntegridad")
    private Integer versionIntegridad;
    @Column(name = "formalizacionConfirmadaEn")
    private OffsetDateTime formalizacionConfirmadaEn;
    @Column(name = "originalExtinguidaEn")
    private OffsetDateTime originalExtinguidaEn;
    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;
    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    protected Refinanciamiento() {
    }

    Refinanciamiento(Integer idExpediente, Integer idOperacionOriginal, BigDecimal deudaMora, BigDecimal pagoInicial,
            BigDecimal reglaPorcentajeMinimo, UUID uuidPagoInicial, Integer idSolicitudNueva, Integer idOperacionNueva,
            String usuario, OffsetDateTime ahora) {
        this.idExpediente = idExpediente;
        this.idOperacionOriginal = idOperacionOriginal;
        this.deudaMora = deudaMora;
        this.pagoInicial = pagoInicial;
        this.reglaPorcentajeMinimo = reglaPorcentajeMinimo;
        this.estado = "FINALIZADO";
        this.registradoEn = ahora;
        this.uuidProceso = UUID.randomUUID();
        this.uuidPagoInicial = uuidPagoInicial;
        this.pagoConfirmadoEn = ahora;
        this.idSolicitudNueva = idSolicitudNueva;
        this.idOperacionNueva = idOperacionNueva;
        this.claveNuevaFormalizacion = "REF-" + idOperacionOriginal;
        this.versionIntegridad = 0;
        this.formalizacionConfirmadaEn = ahora;
        this.originalExtinguidaEn = ahora;
        this.usuarioCreacion = usuario;
        this.fechaCreacion = ahora;
    }

    public Integer getIdRefinanciamiento() { return idRefinanciamiento; }
    public Integer getIdOperacionOriginal() { return idOperacionOriginal; }
    public Integer getIdOperacionNueva() { return idOperacionNueva; }
    public BigDecimal getDeudaMora() { return deudaMora; }
    public BigDecimal getPagoInicial() { return pagoInicial; }
    public String getEstado() { return estado; }
    public OffsetDateTime getRegistradoEn() { return registradoEn; }
}
