package com.danilocs.web_final_project.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BusquedaNormalizadaTest {

    @Test
    void construyePatronSinAcentosNiMayusculas() {
        assertEquals("%bogota%", BusquedaNormalizada.construirPatron("  Bogotá "));
    }

    @Test
    void normalizaLaEneYLaDieresis() {
        assertEquals("%nunez-gutierrez%", BusquedaNormalizada.construirPatron("  Núñez-Gutiérrez "));
    }

    @Test
    void devuelveNullParaTextoNuloOVacio() {
        assertNull(BusquedaNormalizada.construirPatron(null));
        assertNull(BusquedaNormalizada.construirPatron("   "));
    }
}
