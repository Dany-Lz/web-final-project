package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Marca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarcaRepository extends JpaRepository<Marca, String> {

    @EntityGraph(attributePaths = {
            "inscripcion",
            "inscripcion.atleta",
            "inscripcion.competencia",
            "tipoPrueba"
    })
    @Query("""
            SELECT m FROM Marca m
            LEFT JOIN m.inscripcion i
            LEFT JOIN i.atleta a
            LEFT JOIN i.competencia c
            LEFT JOIN m.tipoPrueba tp
            WHERE (:patron IS NULL
                   OR cast(function('translate', lower(a.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR cast(function('translate', lower(a.apellidos), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR cast(function('translate', lower(concat(a.nombre, ' ', a.apellidos)), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron
                   OR a.numId LIKE :patron
                   OR cast(function('translate', lower(c.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') as string) LIKE :patron)
              AND (:idTipoPrueba IS NULL OR tp.idTipoPrueba = :idTipoPrueba)
            ORDER BY CASE WHEN m.fechaRegMarca IS NULL THEN 1 ELSE 0 END ASC,
                     m.fechaRegMarca DESC,
                     c.nombre ASC,
                     a.nombre ASC,
                     a.apellidos ASC,
                     tp.nombre ASC,
                     m.idMarca ASC
            """)
    Page<Marca> buscarPaginado(@Param("patron") String patron,
                               @Param("idTipoPrueba") Integer idTipoPrueba,
                               Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
            FROM Marca m
            WHERE m.idAtleta = :idAtleta
              AND m.idComp = :idComp
              AND m.idTipoPrueba = :idTipoPrueba
            """)
    boolean existeDuplicado(@Param("idAtleta") String idAtleta,
                            @Param("idComp") String idComp,
                            @Param("idTipoPrueba") Integer idTipoPrueba);

    @Query(value = """
            SELECT COALESCE(MAX(CAST(SUBSTRING(id_marca FROM 2) AS integer)), 0)
            FROM marca
            WHERE id_marca ~ '^M[0-9]{3}$'
            """, nativeQuery = true)
    long obtenerMaximoNumero();

    @Query("""
            SELECT m FROM Marca m
            JOIN FETCH m.inscripcion i
            JOIN FETCH i.atleta a
            JOIN FETCH i.competencia c
            JOIN FETCH m.tipoPrueba tp
            WHERE c.id = :idComp
              AND m.puesto IS NOT NULL
              AND m.puesto BETWEEN 1 AND 3
            ORDER BY tp.nombre ASC,
                     tp.idTipoPrueba ASC,
                     m.puesto ASC,
                     a.apellidos ASC,
                     a.nombre ASC,
                     a.id ASC,
                     m.idMarca ASC
            """)
    List<Marca> buscarPodio(@Param("idComp") String idComp);

    @Query("""
            SELECT m FROM Marca m
            JOIN FETCH m.inscripcion i
            JOIN FETCH i.atleta a
            JOIN FETCH i.competencia c
            JOIN FETCH m.tipoPrueba tp
            WHERE m.idAtleta = :idAtleta
              AND tp.idTipoPrueba = :idTipoPrueba
              AND c.estado IN ('En curso', 'Finalizada')
              AND m.valorMarca IS NOT NULL
            ORDER BY CASE WHEN c.fechaInicio IS NULL THEN 1 ELSE 0 END ASC,
                     c.fechaInicio ASC,
                     CASE WHEN m.fechaRegMarca IS NULL THEN 1 ELSE 0 END ASC,
                     m.fechaRegMarca ASC,
                     c.id ASC,
                     m.idMarca ASC
            """)
    List<Marca> buscarProgresion(@Param("idAtleta") String idAtleta,
                                 @Param("idTipoPrueba") Integer idTipoPrueba);
}
