package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.TipoPrueba;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TipoPruebaRepository extends JpaRepository<TipoPrueba, Integer> {

    List<TipoPrueba> findAllByOrderByNombreAscIdTipoPruebaAsc();
}
