package com.grupob.banquito.saludcrediticia.expediente.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "expedientesSalud", schema = "salud")
public class ExpedienteSalud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idExpedienteSalud")
    private Integer idExpedienteSalud;

    @NotNull
    @Column(name = "idOperacion", updatable = false)
    private Integer idOperacion;

    @NotNull
    @Min(0)
    @Column(name = "diasMora")
    private Integer diasMora;

    @Size(max = 30)
    @Column(name = "tramoCodigo")
    private String tramoCodigo;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoExpedienteSalud estado;

    @NotNull
    @Column(name = "ultimaEvaluacion")
    private LocalDate ultimaEvaluacion;

    @NotNull
    @Column(name = "actualizadoEn")
    private OffsetDateTime actualizadoEn;

    @Column(name = "uuidVersionTramo")
    private UUID uuidVersionTramo;

    @NotNull
    @Version
    @Column(name = "versionIntegridad")
    private Integer versionIntegridad;

    @NotNull
    @Size(max = 50)
    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;

    @NotNull
    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    @Size(max = 50)
    @Column(name = "usuarioModificacion")
    private String usuarioModificacion;

    @Column(name = "fechaModificacion")
    private OffsetDateTime fechaModificacion;

    public ExpedienteSalud() {
    }

    public ExpedienteSalud(Integer idExpedienteSalud) {
        this.idExpedienteSalud = idExpedienteSalud;
    }

    public boolean estaCastigado() {
        return estado == EstadoExpedienteSalud.CASTIGADO;
    }

    public Integer getIdExpedienteSalud() {
        return idExpedienteSalud;
    }

    public void setIdExpedienteSalud(Integer idExpedienteSalud) {
        this.idExpedienteSalud = idExpedienteSalud;
    }

    public Integer getIdOperacion() {
        return idOperacion;
    }

    public void setIdOperacion(Integer idOperacion) {
        this.idOperacion = idOperacion;
    }

    public Integer getDiasMora() {
        return diasMora;
    }

    public void setDiasMora(Integer diasMora) {
        this.diasMora = diasMora;
    }

    public String getTramoCodigo() {
        return tramoCodigo;
    }

    public void setTramoCodigo(String tramoCodigo) {
        this.tramoCodigo = tramoCodigo;
    }

    public EstadoExpedienteSalud getEstado() {
        return estado;
    }

    public void setEstado(EstadoExpedienteSalud estado) {
        this.estado = estado;
    }

    public LocalDate getUltimaEvaluacion() {
        return ultimaEvaluacion;
    }

    public void setUltimaEvaluacion(LocalDate ultimaEvaluacion) {
        this.ultimaEvaluacion = ultimaEvaluacion;
    }

    public OffsetDateTime getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(OffsetDateTime actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    public UUID getUuidVersionTramo() {
        return uuidVersionTramo;
    }

    public void setUuidVersionTramo(UUID uuidVersionTramo) {
        this.uuidVersionTramo = uuidVersionTramo;
    }

    public Integer getVersionIntegridad() {
        return versionIntegridad;
    }

    public void setVersionIntegridad(Integer versionIntegridad) {
        this.versionIntegridad = versionIntegridad;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getUsuarioModificacion() {
        return usuarioModificacion;
    }

    public void setUsuarioModificacion(String usuarioModificacion) {
        this.usuarioModificacion = usuarioModificacion;
    }

    public OffsetDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(OffsetDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }
}
