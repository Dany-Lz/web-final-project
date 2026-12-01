package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Atleta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AtletaRepository extends JpaRepository<Atleta, String> {

    @EntityGraph(attributePaths = "pais")
    @Query("""
            SELECT a FROM Atleta a
            LEFT JOIN a.pais p
            WHERE :patron IS NULL
               OR cast(function('translate', lower(a.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(a.apellidos), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(p.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
            ORDER BY a.apellidos ASC, a.nombre ASC
            """)
    Page<Atleta> buscarPaginado(@Param("patron") String patron, Pageable pageable);
}
