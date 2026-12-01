package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CiudadRepositoryTest {

    @Autowired
    private CiudadRepository ciudadRepository;

    @Autowired
    private PaisRepository paisRepository;

    private Pais pais(String id, String nombre) {
        return paisRepository.save(new Pais(id, nombre));
    }

    private Ciudad ciudad(String id, String nombre, Pais pais) {
        return ciudadRepository.saveAndFlush(new Ciudad(id, nombre, pais));
    }

    @Test
    void listaOrdenadoPorPaisLuegoCiudadLuegoId() {
        Pais paisA = pais("QYA", "Aaa PaisCiudadRepo");
        Pais paisB = pais("QYB", "Bbb PaisCiudadRepo");
        ciudad("QQC", "México CiudadRepo", paisA);
        ciudad("QQA", "Zzz CiudadRepo", paisA);
        ciudad("QQB", "Aaa CiudadRepo", paisB);

        Page<Ciudad> pagina = ciudadRepository.buscarPaginado(
                "%ciudadrepo%", PageRequest.of(0, 10));

        List<String> ids = pagina.getContent().stream().map(Ciudad::getId).toList();
        assertEquals(List.of("QQC", "QQA", "QQB"), ids);
    }

    @Test
    void buscaPorIdNombreYPaisSinDistinguirAcentosNiMayusculas() {
        Pais paisA = pais("QYC", "Ccc PaisCiudadRepo");
        ciudad("QQD", "México CiudadRepo", paisA);

        assertEquals(1, ciudadRepository.buscarPaginado(
                "%qqd%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, ciudadRepository.buscarPaginado(
                "%mexico ciudadrepo%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, ciudadRepository.buscarPaginado(
                "%ccc paisciudadrepo%", PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void patronNuloNoFiltraYDevuelveTodasLasCiudades() {
        Pais paisA = pais("QYD", "Ddd PaisCiudadRepo");
        ciudad("QQE", "CiudadRepoSinFiltro", paisA);

        Page<Ciudad> pagina = ciudadRepository.buscarPaginado(null, PageRequest.of(0, 100));

        assertTrue(pagina.getTotalElements() >= 1);
    }

    @Test
    void detectaNombreUnicoDentroDelPaisIgnorandoAcentosYMayusculas() {
        Pais paisA = pais("QYE", "Eee PaisCiudadRepo");
        Pais paisB = pais("QYF", "Fff PaisCiudadRepo");
        ciudad("QQF", "México CiudadRepo", paisA);

        assertTrue(ciudadRepository.existePorNombreNormalizadoEnPais(
                "mexico ciudadrepo", "QYE"));
        assertTrue(ciudadRepository.existePorNombreNormalizadoEnPais(
                "MÉXICO CIUDADREPO", "QYE"));
        assertFalse(ciudadRepository.existePorNombreNormalizadoEnPais(
                "mexico ciudadrepo", "QYF"));
    }

    @Test
    void excluyeLaPropiaCiudadAlComprobarUnicidad() {
        Pais paisA = pais("QYG", "Ggg PaisCiudadRepo");
        ciudad("QQG", "España CiudadRepo", paisA);

        assertFalse(ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo(
                "espana ciudadrepo", "QYG", "QQG"));
        assertTrue(ciudadRepository.existePorNombreNormalizadoEnPaisExcluyendo(
                "espana ciudadrepo", "QYG", "QQZ"));
    }
}
