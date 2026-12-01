package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "CIUDAD")
public class Ciudad {

    @Id
    @Column(name = "id_ciudad", nullable = false, length = 5)
    private String id;

    @Column(name = "nombre_ciudad", nullable = false, length = 100)
    private String nombre;

    @Column(name = "id_pais", nullable = false, length = 3)
    private String idPais;

    @ManyToOne
    @JoinColumn(name = "id_pais", referencedColumnName = "id_pais",
            insertable = false, updatable = false)
    private Pais pais;

    public Ciudad() {
    }

    public Ciudad(String id, String nombre, Pais pais) {
        this.id = id;
        this.nombre = nombre;
        setPais(pais);
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Pais getPais() {
        return pais;
    }

    public String getIdPais() {
        return idPais;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setPais(Pais pais) {
        this.pais = pais;
        this.idPais = pais == null ? null : pais.getId();
    }
}
