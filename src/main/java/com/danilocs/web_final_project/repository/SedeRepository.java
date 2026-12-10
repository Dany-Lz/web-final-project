package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Sede;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SedeRepository extends JpaRepository<Sede, String> {

    @EntityGraph(attributePaths = {"ciudad", "ciudad.pais"})
    @Query("""
            SELECT s FROM Sede s
            LEFT JOIN s.ciudad c
            LEFT JOIN c.pais p
            WHERE :patron IS NULL
               OR cast(function('translate', lower(s.id), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(s.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(c.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
               OR cast(function('translate', lower(p.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
            ORDER BY p.nombre ASC, c.nombre ASC, s.nombre ASC, s.id ASC
            """)
    Page<Sede> buscarPaginado(@Param("patron") String patron, Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Sede s
            WHERE s.ciudad.id = :idCiudad
              AND CAST(function('translate', lower(s.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
                = CAST(function('translate', lower(:nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
            """)
    boolean existePorNombreNormalizadoEnCiudad(
            @Param("nombre") String nombre,
            @Param("idCiudad") String idCiudad);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Sede s
            WHERE s.ciudad.id = :idCiudad
              AND s.id <> :idExcluir
              AND CAST(function('translate', lower(s.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
                = CAST(function('translate', lower(:nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
            """)
    boolean existePorNombreNormalizadoEnCiudadExcluyendo(
            @Param("nombre") String nombre,
            @Param("idCiudad") String idCiudad,
            @Param("idExcluir") String idExcluir);
}
