package com.grupob.banquito.saludcrediticia.solucion.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "reestructuraciones", schema = "salud")
public class Reestructuracion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idReestructuracion")
    private Integer idReestructuracion;
    @Column(name = "idExpediente", updatable = false)
    private Integer idExpediente;
    @Column(name = "idOperacion", updatable = false)
    private Integer idOperacion;
    @Column(name = "plazoAnterior")
    private Integer plazoAnterior;
    @Column(name = "plazoNuevo")
    private Integer plazoNuevo;
    @Column(name = "graciaParcialMeses")
    private Integer graciaParcialMeses;
    @Column(name = "motivo")
    private String motivo;
    @Column(name = "estado")
    private String estado;
    @Column(name = "solicitadoEn", updatable = false)
    private OffsetDateTime solicitadoEn;
    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;
    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    protected Reestructuracion() {
    }

    Reestructuracion(Integer idExpediente, Integer idOperacion, int plazoAnterior, int plazoNuevo, int graciaParcialMeses,
            String motivo, String usuario, OffsetDateTime ahora) {
        this.idExpediente = idExpediente;
        this.idOperacion = idOperacion;
        this.plazoAnterior = plazoAnterior;
        this.plazoNuevo = plazoNuevo;
        this.graciaParcialMeses = graciaParcialMeses;
        this.motivo = motivo;
        this.estado = "APLICADA";
        this.solicitadoEn = ahora;
        this.usuarioCreacion = usuario;
        this.fechaCreacion = ahora;
    }

    public Integer getIdReestructuracion() { return idReestructuracion; }
    public Integer getIdOperacion() { return idOperacion; }
    public Integer getPlazoAnterior() { return plazoAnterior; }
    public Integer getPlazoNuevo() { return plazoNuevo; }
    public Integer getGraciaParcialMeses() { return graciaParcialMeses; }
    public String getMotivo() { return motivo; }
    public String getEstado() { return estado; }
    public OffsetDateTime getSolicitadoEn() { return solicitadoEn; }
}
