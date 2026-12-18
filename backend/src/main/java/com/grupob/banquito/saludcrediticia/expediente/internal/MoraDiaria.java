package com.grupob.banquito.saludcrediticia.expediente.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "morasDiarias", schema = "salud")
public class MoraDiaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMoraDiaria")
    private Integer idMoraDiaria;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idExpediente")
    private ExpedienteSalud expediente;

    @NotNull
    @Column(name = "fechaMora")
    private LocalDate fechaMora;

    @NotNull
    @Min(1)
    @Column(name = "diasMora")
    private Integer diasMora;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "capitalVencido")
    private BigDecimal capitalVencido;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 6, fraction = 4)
    @Column(name = "interesMoraDia")
    private BigDecimal interesMoraDia;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 6, fraction = 4)
    @Column(name = "acumulado")
    private BigDecimal acumulado;

    @NotNull
    @Column(name = "enCuentasOrden")
    private Boolean enCuentasOrden;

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

    public MoraDiaria() {
    }

    public MoraDiaria(Integer idMoraDiaria) {
        this.idMoraDiaria = idMoraDiaria;
    }

    public Integer getIdMoraDiaria() {
        return idMoraDiaria;
    }

    public void setIdMoraDiaria(Integer idMoraDiaria) {
        this.idMoraDiaria = idMoraDiaria;
    }

    public ExpedienteSalud getExpediente() {
        return expediente;
    }

    public void setExpediente(ExpedienteSalud expediente) {
        this.expediente = expediente;
    }

    public LocalDate getFechaMora() {
        return fechaMora;
    }

    public void setFechaMora(LocalDate fechaMora) {
        this.fechaMora = fechaMora;
    }

    public Integer getDiasMora() {
        return diasMora;
    }

    public void setDiasMora(Integer diasMora) {
        this.diasMora = diasMora;
    }

    public BigDecimal getCapitalVencido() {
        return capitalVencido;
    }

    public void setCapitalVencido(BigDecimal capitalVencido) {
        this.capitalVencido = capitalVencido;
    }

    public BigDecimal getInteresMoraDia() {
        return interesMoraDia;
    }

    public void setInteresMoraDia(BigDecimal interesMoraDia) {
        this.interesMoraDia = interesMoraDia;
    }

    public BigDecimal getAcumulado() {
        return acumulado;
    }

    public void setAcumulado(BigDecimal acumulado) {
        this.acumulado = acumulado;
    }

    public Boolean getEnCuentasOrden() {
        return enCuentasOrden;
    }

    public void setEnCuentasOrden(Boolean enCuentasOrden) {
        this.enCuentasOrden = enCuentasOrden;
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
