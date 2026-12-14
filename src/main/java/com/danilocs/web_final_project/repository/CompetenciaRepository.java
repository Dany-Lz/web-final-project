package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Competencia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompetenciaRepository extends JpaRepository<Competencia, String> {

    @EntityGraph(attributePaths = {"sede", "sede.ciudad"})
    @Query("""
            SELECT c FROM Competencia c
            LEFT JOIN c.sede s
            LEFT JOIN s.ciudad ci
            WHERE (:patron IS NULL
                   OR cast(function('translate', lower(c.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR cast(function('translate', lower(s.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR cast(function('translate', lower(ci.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron)
              AND (:estado IS NULL OR c.estado = :estado)
            ORDER BY c.fechaInicio DESC, c.nombre ASC, c.id ASC
            """)
    Page<Competencia> buscarPaginado(@Param("patron") String patron,
                                     @Param("estado") String estado,
                                     Pageable pageable);

    @Query(value = """
            SELECT COALESCE(MAX(CAST(SUBSTRING(id_comp FROM 2) AS integer)), 0)
            FROM competencia
            WHERE id_comp ~ '^C[0-9]+$'
            """, nativeQuery = true)
    long obtenerMaximoNumero();

    @Query(value = "SELECT COUNT(*) FROM inscripcion WHERE id_comp = :id", nativeQuery = true)
    long contarInscripciones(@Param("id") String id);

    @Query("""
            SELECT c FROM Competencia c
            WHERE c.estado IN ('En curso', 'Finalizada')
            ORDER BY CASE WHEN c.fechaInicio IS NULL THEN 1 ELSE 0 END ASC,
                     c.fechaInicio DESC,
                     c.nombre ASC,
                     c.id ASC
            """)
    List<Competencia> buscarElegibles();
}
