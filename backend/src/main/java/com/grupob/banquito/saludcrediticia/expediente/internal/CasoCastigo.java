package com.grupob.banquito.saludcrediticia.expediente.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "casosCastigo", schema = "salud")
public class CasoCastigo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCasoCastigo")
    private Integer idCasoCastigo;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idExpediente")
    private ExpedienteSalud expediente;

    @NotNull
    @Column(name = "fechaNegocio")
    private LocalDate fechaNegocio;

    @NotNull
    @Min(181)
    @Column(name = "diasMora")
    private Integer diasMora;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "saldoCastigado")
    private BigDecimal saldoCastigado;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "provisionExigida")
    private BigDecimal provisionExigida;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoCasoCastigo estado;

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

    public CasoCastigo() {
    }

    public CasoCastigo(Integer idCasoCastigo) {
        this.idCasoCastigo = idCasoCastigo;
    }

    public Integer getIdCasoCastigo() {
        return idCasoCastigo;
    }

    public void setIdCasoCastigo(Integer idCasoCastigo) {
        this.idCasoCastigo = idCasoCastigo;
    }

    public ExpedienteSalud getExpediente() {
        return expediente;
    }

    public void setExpediente(ExpedienteSalud expediente) {
        this.expediente = expediente;
    }

    public LocalDate getFechaNegocio() {
        return fechaNegocio;
    }

    public void setFechaNegocio(LocalDate fechaNegocio) {
        this.fechaNegocio = fechaNegocio;
    }

    public Integer getDiasMora() {
        return diasMora;
    }

    public void setDiasMora(Integer diasMora) {
        this.diasMora = diasMora;
    }

    public BigDecimal getSaldoCastigado() {
        return saldoCastigado;
    }

    public void setSaldoCastigado(BigDecimal saldoCastigado) {
        this.saldoCastigado = saldoCastigado;
    }

    public BigDecimal getProvisionExigida() {
        return provisionExigida;
    }

    public void setProvisionExigida(BigDecimal provisionExigida) {
        this.provisionExigida = provisionExigida;
    }

    public EstadoCasoCastigo getEstado() {
        return estado;
    }

    public void setEstado(EstadoCasoCastigo estado) {
        this.estado = estado;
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
