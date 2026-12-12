package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "COMPETENCIA")
public class Competencia {

    @Id
    @Column(name = "id_comp", nullable = false, length = 5)
    private String id;

    @Column(name = "nombre_comp", nullable = false, length = 100)
    private String nombre;

    @Column(name = "estado", length = 20)
    private String estado;

    @Column(name = "fecha_inicio_comp")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin_prevista")
    private LocalDate fechaFin;

    @Column(name = "id_sede", nullable = false, length = 5)
    private String idSede;

    @ManyToOne
    @JoinColumn(name = "id_sede", referencedColumnName = "id_sede",
            insertable = false, updatable = false)
    private Sede sede;

    public Competencia() {
    }

    public Competencia(String id, String nombre, String estado,
                       LocalDate fechaInicio, LocalDate fechaFin, String idSede) {
        this.id = id;
        this.nombre = nombre;
        this.estado = estado;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.idSede = idSede;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEstado() {
        return estado;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public String getIdSede() {
        return idSede;
    }

    public Sede getSede() {
        return sede;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }

    public void setSede(Sede sede) {
        this.sede = sede;
        this.idSede = sede == null ? null : sede.getId();
    }
}
