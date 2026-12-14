package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Inscripcion;
import com.danilocs.web_final_project.model.InscripcionId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InscripcionRepository extends JpaRepository<Inscripcion, InscripcionId> {

    @EntityGraph(attributePaths = {"atleta", "competencia", "entrenador"})
    @Query("""
            SELECT i FROM Inscripcion i
            JOIN i.atleta a
            JOIN i.competencia c
            WHERE (:patron IS NULL
                   OR cast(function('translate', lower(a.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR cast(function('translate', lower(a.apellidos), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR a.numId LIKE :patron)
              AND (:idComp IS NULL OR c.id = :idComp)
              AND (:estadoComp IS NULL OR c.estado = :estadoComp)
              AND (:resultado IS NULL OR i.resultado = :resultado)
              AND (:completada IS NULL
                   OR (:completada = true AND i.fechaFinReal IS NOT NULL)
                   OR (:completada = false AND i.fechaFinReal IS NULL))
            ORDER BY CASE WHEN i.fechaInicioInsc IS NULL THEN 1 ELSE 0 END ASC,
                     i.fechaInicioInsc DESC,
                     a.nombre ASC,
                     c.nombre ASC,
                     i.id.idAtleta ASC,
                     i.id.idComp ASC
            """)
    Page<Inscripcion> buscarPaginado(@Param("patron") String patron,
                                     @Param("idComp") String idComp,
                                     @Param("estadoComp") String estadoComp,
                                     @Param("resultado") String resultado,
                                     @Param("completada") Boolean completada,
                                     Pageable pageable);

    @Query(value = "SELECT COUNT(*) FROM marca WHERE id_atleta = :idAtleta AND id_comp = :idComp",
            nativeQuery = true)
    long contarMarcas(@Param("idAtleta") String idAtleta, @Param("idComp") String idComp);

    @Query("""
            SELECT a.pais.id AS idPais, SUM(COALESCE(i.cantMedallas, 0)) AS totalMedallas
            FROM Inscripcion i
            JOIN i.atleta a
            JOIN i.competencia c
            WHERE c.estado IN ('En curso', 'Finalizada')
              AND (:idComp IS NULL OR c.id = :idComp)
            GROUP BY a.pais.id
            """)
    List<MedallasPaisProjection> sumarMedallasPorPais(@Param("idComp") String idComp);
}
