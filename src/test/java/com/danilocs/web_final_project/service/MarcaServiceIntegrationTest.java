package com.danilocs.web_final_project.service;

import com.danilocs.web_final_project.dto.MarcaRequestDTO;
import com.danilocs.web_final_project.dto.MarcaResponseDTO;
import com.danilocs.web_final_project.exceptions.ValidacionMarcaException;
import com.danilocs.web_final_project.model.Marca;
import com.danilocs.web_final_project.repository.MarcaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MarcaService.class, ValidadorMarca.class})
class MarcaServiceIntegrationTest {

    private static final String ATLETA_EN_CURSO = "95051200123";
    private static final String COMP_EN_CURSO = "C004";
    private static final String ATLETA_FINALIZADA = "92021000567";
    private static final String COMP_FINALIZADA = "C006";
    private static final String ATLETA_PROGRAMADA = "92021000567";
    private static final String COMP_PROGRAMADA = "C003";
    private static final int TIPO_EXISTENTE = 1;
    private static final int TIPO_LIBRE = 2;
    private static final LocalDate FECHA_EN_CURSO = LocalDate.of(2024, 6, 4);
    private static final LocalDate FECHA_FINALIZADA = LocalDate.of(2024, 1, 16);
    private static final LocalDate FECHA_PROGRAMADA = LocalDate.of(2026, 10, 6);

    @Autowired
    private MarcaService marcaService;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private EntityManager entityManager;

    private String siguienteIdDisponible() {
        return String.format("M%03d", marcaRepository.obtenerMaximoNumero() + 1);
    }

    private void insertarHeredada(String idMarca, BigDecimal valor, Integer puesto,
                                  LocalDate fecha) {
        entityManager.createNativeQuery("""
                INSERT INTO marca (id_marca, id_atleta, id_comp, valor_marca,
                                   puesto, fecha_reg_marca, id_tipo_prueba)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """)
                .setParameter(1, idMarca)
                .setParameter(2, ATLETA_EN_CURSO)
                .setParameter(3, COMP_EN_CURSO)
                .setParameter(4, valor)
                .setParameter(5, puesto)
                .setParameter(6, fecha)
                .setParameter(7, TIPO_LIBRE)
                .executeUpdate();
    }

    @Test
    void creaUnaMarcaRealEnUnaCompetenciaEnCursoYGeneraElSiguienteId() {
        long cantidadInicial = marcaRepository.count();
        String idEsperado = siguienteIdDisponible();

        MarcaResponseDTO creada = marcaService.crear(new MarcaRequestDTO(
                ATLETA_EN_CURSO, COMP_EN_CURSO, TIPO_LIBRE,
                new BigDecimal("5.50"), 3, FECHA_EN_CURSO));

        assertEquals(idEsperado, creada.idMarca());
        assertEquals(ATLETA_EN_CURSO, creada.idAtleta());
        assertEquals(COMP_EN_CURSO, creada.idComp());
        assertEquals("Juegos Nacionales", creada.nombreComp());
        assertEquals("En curso", creada.estadoComp());
        assertEquals(TIPO_LIBRE, creada.idTipoPrueba());
        assertEquals("200m planos", creada.nombreTipoPrueba());
        assertEquals(new BigDecimal("5.50"), creada.valorMarca());
        assertEquals(3, creada.puesto());
        assertEquals(FECHA_EN_CURSO, creada.fechaRegMarca());
        assertEquals(cantidadInicial + 1, marcaRepository.count());

        Marca persistida = marcaRepository.findById(idEsperado).orElseThrow();
        assertEquals(ATLETA_EN_CURSO, persistida.getIdAtleta());
        assertEquals(COMP_EN_CURSO, persistida.getIdComp());
        assertEquals(TIPO_LIBRE, persistida.getIdTipoPrueba());
        assertEquals(new BigDecimal("5.50"), persistida.getValorMarca());
        assertEquals(3, persistida.getPuesto());
        assertEquals(FECHA_EN_CURSO, persistida.getFechaRegMarca());
    }

    @Test
    void creaUnaMarcaRealEnUnaCompetenciaFinalizada() {
        String idEsperado = siguienteIdDisponible();

        MarcaResponseDTO creada = marcaService.crear(new MarcaRequestDTO(
                ATLETA_FINALIZADA, COMP_FINALIZADA, TIPO_LIBRE,
                new BigDecimal("8.25"), 2, FECHA_FINALIZADA));

        assertEquals(idEsperado, creada.idMarca());
        assertEquals("Campeonato Mundial", creada.nombreComp());
        assertEquals("Finalizada", creada.estadoComp());
        assertEquals(new BigDecimal("8.25"), creada.valorMarca());
        assertEquals(2, creada.puesto());
        assertEquals(FECHA_FINALIZADA, creada.fechaRegMarca());
        assertTrue(marcaRepository.existsById(idEsperado));
    }

    @Test
    void rechazaElAltaEnUnaCompetenciaProgramada() {
        long cantidadInicial = marcaRepository.count();

        ValidacionMarcaException excepcion = assertThrows(
                ValidacionMarcaException.class,
                () -> marcaService.crear(new MarcaRequestDTO(
                        ATLETA_PROGRAMADA, COMP_PROGRAMADA, TIPO_LIBRE,
                        new BigDecimal("5.50"), 1, FECHA_PROGRAMADA)));

        assertEquals(ValidadorMarca.MENSAJE_COMPETENCIA_NO_HABILITADA,
                excepcion.getMessage());
        assertEquals(cantidadInicial, marcaRepository.count());
    }

    @Test
    void rechazaElDuplicadoRealPorInscripcionYTipoDePrueba() {
        long cantidadInicial = marcaRepository.count();

        ValidacionMarcaException excepcion = assertThrows(
                ValidacionMarcaException.class,
                () -> marcaService.crear(new MarcaRequestDTO(
                        ATLETA_EN_CURSO, COMP_EN_CURSO, TIPO_EXISTENTE,
                        new BigDecimal("9.99"), 1, FECHA_EN_CURSO)));

        assertEquals(ValidadorMarca.MENSAJE_DUPLICADO, excepcion.getMessage());
        assertEquals(cantidadInicial, marcaRepository.count());
    }

    @Test
    void editaUnaMarcaConservandoUnaFechaHeredadaFueraDelRango() {
        LocalDate heredada = LocalDate.of(2020, 1, 1);
        insertarHeredada("M900", new BigDecimal("9.00"), 2, heredada);

        MarcaResponseDTO actualizada = marcaService.actualizar("M900",
                new MarcaRequestDTO(ATLETA_EN_CURSO, COMP_EN_CURSO, TIPO_LIBRE,
                        new BigDecimal("9.75"), 1, heredada));

        assertEquals("M900", actualizada.idMarca());
        assertEquals(new BigDecimal("9.75"), actualizada.valorMarca());
        assertEquals(1, actualizada.puesto());
        assertEquals(heredada, actualizada.fechaRegMarca());
        assertEquals("Juegos Nacionales", actualizada.nombreComp());
        assertEquals("200m planos", actualizada.nombreTipoPrueba());

        Marca persistida = marcaRepository.findById("M900").orElseThrow();
        assertEquals(new BigDecimal("9.75"), persistida.getValorMarca());
        assertEquals(1, persistida.getPuesto());
        assertEquals(heredada, persistida.getFechaRegMarca());
    }

    @Test
    void rechazaModificarLaFechaHeredadaFueraDelRango() {
        LocalDate heredada = LocalDate.of(2020, 1, 1);
        insertarHeredada("M901", new BigDecimal("9.00"), 2, heredada);

        ValidacionMarcaException excepcion = assertThrows(
                ValidacionMarcaException.class,
                () -> marcaService.actualizar("M901",
                        new MarcaRequestDTO(ATLETA_EN_CURSO, COMP_EN_CURSO, TIPO_LIBRE,
                                new BigDecimal("9.75"), 1,
                                LocalDate.of(2020, 1, 2))));

        assertEquals(ValidadorMarca.MENSAJE_FECHA_ANTERIOR, excepcion.getMessage());
        Marca persistida = marcaRepository.findById("M901").orElseThrow();
        assertEquals(new BigDecimal("9.00"), persistida.getValorMarca());
        assertEquals(2, persistida.getPuesto());
        assertEquals(heredada, persistida.getFechaRegMarca());
    }

    @Test
    void eliminaUnaMarcaRealDeLaBaseDeDatos() {
        long cantidadInicial = marcaRepository.count();
        assertTrue(marcaRepository.existsById("M002"));

        marcaService.eliminar("M002");

        assertFalse(marcaRepository.existsById("M002"));
        assertEquals(cantidadInicial - 1, marcaRepository.count());
    }

    @Test
    void conservaIntactosLosDatosHeredadosConNulosEIdDistinto() {
        long maximoInicial = marcaRepository.obtenerMaximoNumero();
        insertarHeredada("M1234", null, null, null);

        MarcaResponseDTO heredada = marcaService.obtener("M1234");

        assertEquals("M1234", heredada.idMarca());
        assertEquals(ATLETA_EN_CURSO, heredada.idAtleta());
        assertEquals(COMP_EN_CURSO, heredada.idComp());
        assertEquals("Juegos Nacionales", heredada.nombreComp());
        assertEquals(TIPO_LIBRE, heredada.idTipoPrueba());
        assertEquals("200m planos", heredada.nombreTipoPrueba());
        assertNull(heredada.valorMarca());
        assertNull(heredada.puesto());
        assertNull(heredada.fechaRegMarca());
        assertEquals(maximoInicial, marcaRepository.obtenerMaximoNumero());

        Marca persistida = marcaRepository.findById("M1234").orElseThrow();
        assertNull(persistida.getValorMarca());
        assertNull(persistida.getPuesto());
        assertNull(persistida.getFechaRegMarca());
    }
}
