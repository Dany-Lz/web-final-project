package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ENTRENADOR")
public class Entrenador {

    @Id
    @Column(name = "ci_entren", nullable = false, length = 11)
    private String ci;

    @Column(name = "nombre_entren", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellidos_entren", nullable = false, length = 100)
    private String apellidos;

    @Column(name = "direccion_entren", length = 200)
    private String direccion;

    public Entrenador() {
    }

    public Entrenador(String ci, String nombre, String apellidos, String direccion) {
        this.ci = ci;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.direccion = direccion;
    }

    public String getCi() {
        return ci;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setCi(String ci) {
        this.ci = ci;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }
}
