package com.danilocs.web_final_project.repository;

import com.danilocs.web_final_project.model.Atleta;
import com.danilocs.web_final_project.model.Pais;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AtletaRepositoryTest {

    @Autowired
    private AtletaRepository atletaRepository;

    @Autowired
    private PaisRepository paisRepository;

    private Pais pais(String id, String nombre) {
        return paisRepository.findById(id).orElseGet(() -> paisRepository.save(new Pais(id, nombre)));
    }

    private Atleta atleta(int numero, String nombre, String apellidos, Pais pais) {
        String id = String.format("%011d", numero);
        return atletaRepository.save(new Atleta(
                id, nombre, apellidos, LocalDate.of(2000, 1, 1), "M", "5551234567", "Amateur", pais));
    }

    @Test
    void ordenaPorApellidosYNombre() {
        Pais pais = pais("ZZO", "ZzPaisOrden");
        atleta(1, "Bruno", "Zulu", pais);
        atleta(2, "Carla", "Alfa", pais);
        atleta(3, "Ana", "Alfa", pais);

        Page<Atleta> pagina = atletaRepository.buscarPaginado("%zzpaisorden%", PageRequest.of(0, 10));

        assertEquals(List.of("Alfa", "Alfa", "Zulu"),
                pagina.getContent().stream().map(Atleta::getApellidos).toList());
        assertEquals(List.of("Ana", "Carla", "Bruno"),
                pagina.getContent().stream().map(Atleta::getNombre).toList());
    }

    @Test
    void filtraPorNombreSinAcentosNiMayusculas() {
        Pais pais = pais("ZZF", "ZzPaisFiltro");
        atleta(1, "Josézz", "Uno", pais);
        atleta(2, "Mariazz", "Dos", pais);

        Page<Atleta> pagina = atletaRepository.buscarPaginado("%josezz%", PageRequest.of(0, 10));

        assertEquals(1, pagina.getTotalElements());
        assertEquals("Josézz", pagina.getContent().get(0).getNombre());
    }

    @Test
    void filtraPorPaisSinAcentosNiMayusculas() {
        Pais mexico = pais("ZZM", "Méxicozz");
        Pais cuba = pais("ZZC", "Cubazz");
        atleta(1, "Pedro", "PaisUno", mexico);
        atleta(2, "Pablo", "PaisDos", cuba);

        Page<Atleta> pagina = atletaRepository.buscarPaginado("%mexicozz%", PageRequest.of(0, 10));

        assertEquals(1, pagina.getTotalElements());
        assertEquals("Méxicozz", pagina.getContent().get(0).getPais().getNombre());
    }

    @Test
    void paginaSobreElConjuntoFiltrado() {
        Pais pais = pais("ZZP", "ZzPaginacion");
        for (int i = 0; i < 12; i++) {
            atleta(100 + i, "Atleta" + (char) ('A' + i), "Paginado", pais);
        }

        Page<Atleta> primera = atletaRepository.buscarPaginado("%zzpaginacion%", PageRequest.of(0, 5));
        Page<Atleta> ultima = atletaRepository.buscarPaginado("%zzpaginacion%", PageRequest.of(2, 5));

        assertEquals(5, primera.getContent().size());
        assertEquals(12, primera.getTotalElements());
        assertEquals(3, primera.getTotalPages());
        assertEquals(2, ultima.getContent().size());
    }

    @Test
    void paginaFueraDeRangoDevuelveVacioConTotales() {
        Pais pais = pais("ZZX", "ZzFueraRango");
        for (int i = 0; i < 12; i++) {
            atleta(200 + i, "Rango" + (char) ('A' + i), "Rango", pais);
        }

        Page<Atleta> pagina = atletaRepository.buscarPaginado("%zzfuerarango%", PageRequest.of(5, 5));

        assertTrue(pagina.getContent().isEmpty());
        assertEquals(12, pagina.getTotalElements());
        assertEquals(3, pagina.getTotalPages());
    }
}
