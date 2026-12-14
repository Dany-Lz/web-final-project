package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Pais;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaisRepository extends JpaRepository<Pais, String> {

    List<Pais> findAllByOrderByNombreAsc();

    List<Pais> findAllByOrderByNombreAscIdAsc();

    @Query("""
            SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
            FROM Pais p
            WHERE CAST(function('translate', lower(p.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
                = CAST(function('translate', lower(:nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
            """)
    boolean existePorNombreNormalizado(@Param("nombre") String nombre);

    @Query("""
            SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END
            FROM Pais p
            WHERE p.id <> :idExcluir
              AND CAST(function('translate', lower(p.nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
                = CAST(function('translate', lower(:nombre), '\u00e1\u00e9\u00ed\u00f3\u00fa\u00fc\u00f1', 'aeiouun') AS string)
            """)
    boolean existePorNombreNormalizadoExcluyendo(
            @Param("nombre") String nombre,
            @Param("idExcluir") String idExcluir);
}
