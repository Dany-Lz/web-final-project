package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "INSCRIPCION")
public class Inscripcion {

    @EmbeddedId
    private InscripcionId id;

    @Column(name = "fecha_inicio_insc")
    private LocalDate fechaInicioInsc;

    @Column(name = "fecha_fin_real")
    private LocalDate fechaFinReal;

    @Column(name = "resultado", length = 50)
    private String resultado;

    @Column(name = "esta_completa", insertable = false, updatable = false)
    private Boolean estaCompleta;

    @Column(name = "cant_medallas")
    private Integer cantMedallas;

    @Column(name = "ci_entren", length = 11, insertable = false, updatable = false)
    private String ciEntren;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_atleta", referencedColumnName = "id_atleta",
            insertable = false, updatable = false)
    private Atleta atleta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_comp", referencedColumnName = "id_comp",
            insertable = false, updatable = false)
    private Competencia competencia;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ci_entren", referencedColumnName = "ci_entren")
    private Entrenador entrenador;

    public Inscripcion() {
    }

    public Inscripcion(InscripcionId id, LocalDate fechaInicioInsc, LocalDate fechaFinReal,
                       String resultado, Integer cantMedallas, Entrenador entrenador) {
        this.id = id;
        this.fechaInicioInsc = fechaInicioInsc;
        this.fechaFinReal = fechaFinReal;
        this.resultado = resultado;
        this.cantMedallas = cantMedallas;
        setEntrenador(entrenador);
    }

    public InscripcionId getId() {
        return id;
    }

    public LocalDate getFechaInicioInsc() {
        return fechaInicioInsc;
    }

    public LocalDate getFechaFinReal() {
        return fechaFinReal;
    }

    public String getResultado() {
        return resultado;
    }

    public Boolean getEstaCompleta() {
        return estaCompleta;
    }

    public Integer getCantMedallas() {
        return cantMedallas;
    }

    public String getCiEntren() {
        return ciEntren;
    }

    public Atleta getAtleta() {
        return atleta;
    }

    public Competencia getCompetencia() {
        return competencia;
    }

    public Entrenador getEntrenador() {
        return entrenador;
    }

    public void setId(InscripcionId id) {
        this.id = id;
    }

    public void setFechaInicioInsc(LocalDate fechaInicioInsc) {
        this.fechaInicioInsc = fechaInicioInsc;
    }

    public void setFechaFinReal(LocalDate fechaFinReal) {
        this.fechaFinReal = fechaFinReal;
    }

    public void setResultado(String resultado) {
        this.resultado = resultado;
    }

    public void setCantMedallas(Integer cantMedallas) {
        this.cantMedallas = cantMedallas;
    }

    public void setCiEntren(String ciEntren) {
        this.ciEntren = ciEntren;
    }

    public void setAtleta(Atleta atleta) {
        this.atleta = atleta;
    }

    public void setCompetencia(Competencia competencia) {
        this.competencia = competencia;
    }

    public void setEntrenador(Entrenador entrenador) {
        this.entrenador = entrenador;
        this.ciEntren = entrenador == null ? null : entrenador.getCi();
    }
}
