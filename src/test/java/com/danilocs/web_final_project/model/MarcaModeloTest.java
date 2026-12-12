package com.danilocs.web_final_project.model;

import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarcaModeloTest {

    private Field campo(Class<?> tipo, String nombre) throws NoSuchFieldException {
        return tipo.getDeclaredField(nombre);
    }

    private Column columna(Class<?> tipo, String nombre) throws NoSuchFieldException {
        return campo(tipo, nombre).getAnnotation(Column.class);
    }

    @Test
    void marcaMapeaLaTablaYLasColumnasExactas() throws NoSuchFieldException {
        assertEquals("MARCA", Marca.class.getAnnotation(Table.class).name());

        Column idMarca = columna(Marca.class, "idMarca");
        assertEquals("id_marca", idMarca.name());
        assertFalse(idMarca.nullable());
        assertEquals(5, idMarca.length());

        Column idAtleta = columna(Marca.class, "idAtleta");
        assertEquals("id_atleta", idAtleta.name());
        assertFalse(idAtleta.nullable());
        assertEquals(11, idAtleta.length());

        Column idComp = columna(Marca.class, "idComp");
        assertEquals("id_comp", idComp.name());
        assertFalse(idComp.nullable());
        assertEquals(5, idComp.length());

        Column valor = columna(Marca.class, "valorMarca");
        assertEquals("valor_marca", valor.name());
        assertEquals(10, valor.precision());
        assertEquals(2, valor.scale());
        assertTrue(valor.nullable());

        Column puesto = columna(Marca.class, "puesto");
        assertEquals("puesto", puesto.name());
        assertTrue(puesto.nullable());

        Column fecha = columna(Marca.class, "fechaRegMarca");
        assertEquals("fecha_reg_marca", fecha.name());
        assertTrue(fecha.nullable());

        Column idTipo = columna(Marca.class, "idTipoPrueba");
        assertEquals("id_tipo_prueba", idTipo.name());
        assertFalse(idTipo.nullable());
    }

    @Test
    void tipoPruebaMapeaLaTablaYLasColumnasExactas() throws NoSuchFieldException {
        assertEquals("TIPO_PRUEBA", TipoPrueba.class.getAnnotation(Table.class).name());

        Column id = columna(TipoPrueba.class, "idTipoPrueba");
        assertEquals("id_tipo_prueba", id.name());
        assertFalse(id.nullable());

        Column nombre = columna(TipoPrueba.class, "nombre");
        assertEquals("nombre", nombre.name());
        assertFalse(nombre.nullable());
        assertEquals(100, nombre.length());

        Column unidad = columna(TipoPrueba.class, "unidadMedida");
        assertEquals("unidad_medida", unidad.name());
        assertFalse(unidad.nullable());
        assertEquals(20, unidad.length());
    }

    @Test
    void lasAsociacionesDeMarcaSonDeSoloLectura() throws NoSuchFieldException {
        Field inscripcion = campo(Marca.class, "inscripcion");
        assertNotNull(inscripcion.getAnnotation(ManyToOne.class));
        JoinColumns inscripcionJoin = inscripcion.getAnnotation(JoinColumns.class);
        assertNotNull(inscripcionJoin);
        assertEquals(2, inscripcionJoin.value().length);
        for (JoinColumn join : inscripcionJoin.value()) {
            assertFalse(join.insertable());
            assertFalse(join.updatable());
        }

        Field tipo = campo(Marca.class, "tipoPrueba");
        assertNotNull(tipo.getAnnotation(ManyToOne.class));
        JoinColumn tipoJoin = tipo.getAnnotation(JoinColumn.class);
        assertNotNull(tipoJoin);
        assertEquals("id_tipo_prueba", tipoJoin.name());
        assertFalse(tipoJoin.insertable());
        assertFalse(tipoJoin.updatable());
    }
}
