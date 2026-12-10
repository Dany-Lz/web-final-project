package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "SEDE")
public class Sede {

    @Id
    @Column(name = "id_sede", nullable = false, length = 5)
    private String id;

    @Column(name = "nombre_sede", nullable = false, length = 100)
    private String nombre;

    @Column(name = "id_ciudad", nullable = false, length = 5)
    private String idCiudad;

    @ManyToOne
    @JoinColumn(name = "id_ciudad", referencedColumnName = "id_ciudad",
            insertable = false, updatable = false)
    private Ciudad ciudad;

    public Sede() {
    }

    public Sede(String id, String nombre, Ciudad ciudad) {
        this.id = id;
        this.nombre = nombre;
        setCiudad(ciudad);
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getIdCiudad() {
        return idCiudad;
    }

    public Ciudad getCiudad() {
        return ciudad;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setCiudad(Ciudad ciudad) {
        this.ciudad = ciudad;
        this.idCiudad = ciudad == null ? null : ciudad.getId();
    }
}
