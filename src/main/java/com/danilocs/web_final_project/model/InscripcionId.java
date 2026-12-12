package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class InscripcionId implements Serializable {

    @Column(name = "id_atleta", nullable = false, length = 11)
    private String idAtleta;

    @Column(name = "id_comp", nullable = false, length = 5)
    private String idComp;

    public InscripcionId() {
    }

    public InscripcionId(String idAtleta, String idComp) {
        this.idAtleta = idAtleta;
        this.idComp = idComp;
    }

    public String getIdAtleta() {
        return idAtleta;
    }

    public String getIdComp() {
        return idComp;
    }

    public void setIdAtleta(String idAtleta) {
        this.idAtleta = idAtleta;
    }

    public void setIdComp(String idComp) {
        this.idComp = idComp;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof InscripcionId that)) {
            return false;
        }
        return Objects.equals(idAtleta, that.idAtleta)
                && Objects.equals(idComp, that.idComp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idAtleta, idComp);
    }
}
