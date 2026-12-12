package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "TIPO_PRUEBA")
public class TipoPrueba {

    @Id
    @Column(name = "id_tipo_prueba", nullable = false)
    private Integer idTipoPrueba;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "unidad_medida", nullable = false, length = 20)
    private String unidadMedida;

    public TipoPrueba() {
    }

    public TipoPrueba(Integer idTipoPrueba, String nombre, String unidadMedida) {
        this.idTipoPrueba = idTipoPrueba;
        this.nombre = nombre;
        this.unidadMedida = unidadMedida;
    }

    public Integer getIdTipoPrueba() {
        return idTipoPrueba;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }
}
