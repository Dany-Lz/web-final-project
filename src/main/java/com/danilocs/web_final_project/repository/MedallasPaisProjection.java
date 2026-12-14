package com.danilocs.web_final_project.repository;

/**
 * Proyección de la suma de medallas agrupada por país.
 */
public interface MedallasPaisProjection {

    String getIdPais();

    Long getTotalMedallas();
}
