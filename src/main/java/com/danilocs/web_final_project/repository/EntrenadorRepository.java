package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Entrenador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EntrenadorRepository extends JpaRepository<Entrenador, String> {

    @Query("""
            SELECT e FROM Entrenador e
            WHERE :patron IS NULL
               OR cast(function('translate', lower(e.ci), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(e.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(e.apellidos), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
            ORDER BY e.apellidos ASC, e.nombre ASC, e.ci ASC
            """)
    Page<Entrenador> buscarPaginado(@Param("patron") String patron, Pageable pageable);

    @Query(value = "SELECT COUNT(*) FROM inscripcion WHERE ci_entren = :ci", nativeQuery = true)
    long contarInscripciones(@Param("ci") String ci);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE inscripcion SET ci_entren = NULL WHERE ci_entren = :ci", nativeQuery = true)
    int desasignarInscripciones(@Param("ci") String ci);
}
