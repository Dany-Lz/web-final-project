package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Ciudad;
import com.danilocs.web_final_project.model.Pais;
import com.danilocs.web_final_project.model.Sede;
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
class SedeRepositoryTest {

    @Autowired
    private SedeRepository sedeRepository;

    @Autowired
    private CiudadRepository ciudadRepository;

    @Autowired
    private PaisRepository paisRepository;

    private Pais pais(String id, String nombre) {
        return paisRepository.saveAndFlush(new Pais(id, nombre));
    }

    private Ciudad ciudad(String id, String nombre, Pais pais) {
        return ciudadRepository.saveAndFlush(new Ciudad(id, nombre, pais));
    }

    private Sede sede(String id, String nombre, Ciudad ciudad) {
        return sedeRepository.saveAndFlush(new Sede(id, nombre, ciudad));
    }

    @Test
    void listaOrdenadoPorPaisLuegoCiudadLuegoSedeLuegoId() {
        Pais paisA = pais("QPA", "Aaa PaisSedeRepo");
        Pais paisB = pais("QPB", "Bbb PaisSedeRepo");
        Ciudad ciudadA = ciudad("QCA", "Aaa CiudadSedeRepo", paisA);
        Ciudad ciudadB = ciudad("QCB", "Bbb CiudadSedeRepo", paisA);
        Ciudad ciudadC = ciudad("QCC", "Aaa CiudadSedeRepo", paisB);
        sede("QSD", "Zzz SedeRepo", ciudadB);
        sede("QSA", "Aaa SedeRepo", ciudadB);
        sede("QSF", "Aaa SedeRepo", ciudadB);
        sede("QSB", "Mmm SedeRepo", ciudadA);
        sede("QSC", "Aaa SedeRepo", ciudadC);

        Page<Sede> pagina = sedeRepository.buscarPaginado(
                "%sederepo%", PageRequest.of(0, 10));

        List<String> ids = pagina.getContent().stream().map(Sede::getId).toList();
        assertEquals(List.of("QSB", "QSA", "QSF", "QSD", "QSC"), ids);
    }

    @Test
    void buscaPorIdNombreCiudadYPaisSinDistinguirAcentosNiMayusculas() {
        Pais pais = pais("QPD", "España PaisSedeRepo");
        Ciudad ciudad = ciudad("QCD", "México CiudadSedeRepo", pais);
        sede("QSE", "Estadio Ñandú Güira SedeRepo", ciudad);

        assertEquals(1, sedeRepository.buscarPaginado(
                "%qse%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, sedeRepository.buscarPaginado(
                "%nandu guira sederepo%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, sedeRepository.buscarPaginado(
                "%mexico ciudadsederepo%", PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, sedeRepository.buscarPaginado(
                "%espana paissederepo%", PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void patronNuloNoFiltraYDevuelveTodasLasSedes() {
        Pais pais = pais("QPE", "Eee PaisSedeRepo");
        Ciudad ciudad = ciudad("QCE", "Eee CiudadSedeRepo", pais);
        sede("QSF", "SedeRepoSinFiltro", ciudad);

        Page<Sede> pagina = sedeRepository.buscarPaginado(null, PageRequest.of(0, 100));

        assertTrue(pagina.getTotalElements() >= 1);
    }

    @Test
    void detectaNombreUnicoDentroDeLaCiudadIgnorandoAcentosYMayusculas() {
        Pais pais = pais("QPF", "Fff PaisSedeRepo");
        Ciudad ciudad = ciudad("QCF", "Fff CiudadSedeRepo", pais);
        Ciudad otraCiudad = ciudad("QCG", "Ggg CiudadSedeRepo", pais);
        sede("QSG", "España SedeRepo", ciudad);

        assertTrue(sedeRepository.existePorNombreNormalizadoEnCiudad(
                "espana sederepo", "QCF"));
        assertTrue(sedeRepository.existePorNombreNormalizadoEnCiudad(
                "ESPAÑA SEDEREPO", "QCF"));
        assertFalse(sedeRepository.existePorNombreNormalizadoEnCiudad(
                "espana sederepo", "QCG"));
    }

    @Test
    void excluyeLaPropiaSedeAlComprobarUnicidad() {
        Pais pais = pais("QPH", "Hhh PaisSedeRepo");
        Ciudad ciudad = ciudad("QCH", "Hhh CiudadSedeRepo", pais);
        sede("QSH", "España SedeRepo", ciudad);

        assertFalse(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo(
                "espana sederepo", "QCH", "QSH"));
        assertTrue(sedeRepository.existePorNombreNormalizadoEnCiudadExcluyendo(
                "espana sederepo", "QCH", "QSZ"));
    }
}
