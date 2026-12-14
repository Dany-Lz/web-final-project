package com.danilocs.web_final_project.dto;

import com.danilocs.web_final_project.model.Rol;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthDTOsTest {

    private final JsonMapper objectMapper = JsonMapper.builder().build();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void loginRequestDeserializaElContrato() throws Exception {
        LoginRequestDTO dto = objectMapper.readValue(
                "{\"usuario\":\"Ana\",\"clave\":\"secreta123\"}", LoginRequestDTO.class);

        assertEquals("Ana", dto.usuario());
        assertEquals("secreta123", dto.clave());
    }

    @Test
    void loginRequestValidaCamposObligatorios() {
        Set<ConstraintViolation<LoginRequestDTO>> violaciones =
                validator.validate(new LoginRequestDTO("", null));

        assertEquals(2, violaciones.size());
    }

    @Test
    void usuarioRequestValidaUsuarioCorreoYClave() {
        UsuarioRequestDTO dto = new UsuarioRequestDTO("ab", "correo-invalido", "corta", Rol.CONSULTOR);

        Set<String> mensajes = validator.validate(dto).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());

        assertTrue(mensajes.contains("El usuario debe tener entre 3 y 50 caracteres."));
        assertTrue(mensajes.contains("El correo no tiene un formato válido."));
        assertTrue(mensajes.contains("La contraseña debe tener entre 8 y 72 caracteres."));
    }

    @Test
    void resetClaveRechazaMenosDeOchoCaracteres() {
        Set<ConstraintViolation<ResetClaveRequestDTO>> violaciones =
                validator.validate(new ResetClaveRequestDTO("corta"));

        assertEquals(1, violaciones.size());
        assertEquals("La nueva contraseña debe tener entre 8 y 72 caracteres.",
                violaciones.iterator().next().getMessage());
    }

    @Test
    void respuestaDeUsuarioNoExponeClaveHash() {
        String json = objectMapper.writeValueAsString(
                new UsuarioResponseDTO(1L, "Ana", "ana@example.com", Rol.ORGANIZADOR, true));

        assertFalse(json.contains("claveHash"));
        assertTrue(json.contains("\"id\":1"));
        assertTrue(json.contains("\"usuario\":\"Ana\""));
        assertTrue(json.contains("\"rol\":\"ORGANIZADOR\""));
        assertTrue(json.contains("\"activo\":true"));
    }

    @Test
    void loginResponseSerializaTokenUsuarioCorreoYRol() {
        String json = objectMapper.writeValueAsString(
                new LoginResponseDTO("token-jwt", "Ana", "ana@example.com", Rol.ADMINISTRADOR));

        assertTrue(json.contains("\"token\":\"token-jwt\""));
        assertTrue(json.contains("\"usuario\":\"Ana\""));
        assertTrue(json.contains("\"correo\":\"ana@example.com\""));
        assertTrue(json.contains("\"rol\":\"ADMINISTRADOR\""));
        assertFalse(json.contains("clave"));
    }
}
