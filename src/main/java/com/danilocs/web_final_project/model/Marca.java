package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "MARCA")
public class Marca {

    @Id
    @Column(name = "id_marca", nullable = false, length = 5)
    private String idMarca;

    @Column(name = "id_atleta", nullable = false, length = 11)
    private String idAtleta;

    @Column(name = "id_comp", nullable = false, length = 5)
    private String idComp;

    @Column(name = "valor_marca", precision = 10, scale = 2)
    private BigDecimal valorMarca;

    @Column(name = "puesto")
    private Integer puesto;

    @Column(name = "fecha_reg_marca")
    private LocalDate fechaRegMarca;

    @Column(name = "id_tipo_prueba", nullable = false)
    private Integer idTipoPrueba;

    @ManyToOne
    @JoinColumns({
            @JoinColumn(name = "id_atleta", referencedColumnName = "id_atleta",
                    insertable = false, updatable = false),
            @JoinColumn(name = "id_comp", referencedColumnName = "id_comp",
                    insertable = false, updatable = false)
    })
    private Inscripcion inscripcion;

    @ManyToOne
    @JoinColumn(name = "id_tipo_prueba", referencedColumnName = "id_tipo_prueba",
            insertable = false, updatable = false)
    private TipoPrueba tipoPrueba;

    public Marca() {
    }

    public Marca(String idMarca, String idAtleta, String idComp, BigDecimal valorMarca,
                 Integer puesto, LocalDate fechaRegMarca, Integer idTipoPrueba) {
        this.idMarca = idMarca;
        this.idAtleta = idAtleta;
        this.idComp = idComp;
        this.valorMarca = valorMarca;
        this.puesto = puesto;
        this.fechaRegMarca = fechaRegMarca;
        this.idTipoPrueba = idTipoPrueba;
    }

    public String getIdMarca() {
        return idMarca;
    }

    public String getIdAtleta() {
        return idAtleta;
    }

    public String getIdComp() {
        return idComp;
    }

    public BigDecimal getValorMarca() {
        return valorMarca;
    }

    public Integer getPuesto() {
        return puesto;
    }

    public LocalDate getFechaRegMarca() {
        return fechaRegMarca;
    }

    public Integer getIdTipoPrueba() {
        return idTipoPrueba;
    }

    public Inscripcion getInscripcion() {
        return inscripcion;
    }

    public TipoPrueba getTipoPrueba() {
        return tipoPrueba;
    }

    public void setIdMarca(String idMarca) {
        this.idMarca = idMarca;
    }

    public void setIdAtleta(String idAtleta) {
        this.idAtleta = idAtleta;
    }

    public void setIdComp(String idComp) {
        this.idComp = idComp;
    }

    public void setValorMarca(BigDecimal valorMarca) {
        this.valorMarca = valorMarca;
    }

    public void setPuesto(Integer puesto) {
        this.puesto = puesto;
    }

    public void setFechaRegMarca(LocalDate fechaRegMarca) {
        this.fechaRegMarca = fechaRegMarca;
    }

    public void setIdTipoPrueba(Integer idTipoPrueba) {
        this.idTipoPrueba = idTipoPrueba;
    }

    public void setInscripcion(Inscripcion inscripcion) {
        this.inscripcion = inscripcion;
    }

    public void setTipoPrueba(TipoPrueba tipoPrueba) {
        this.tipoPrueba = tipoPrueba;
    }
}
