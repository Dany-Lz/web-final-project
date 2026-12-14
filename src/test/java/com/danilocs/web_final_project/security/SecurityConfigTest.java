package com.danilocs.web_final_project.security;

import com.danilocs.web_final_project.model.Rol;
import com.danilocs.web_final_project.model.Usuario;
import com.danilocs.web_final_project.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String tokenConsultor;
    private String tokenOrganizador;
    private String tokenAdministrador;

    @BeforeEach
    void prepararCuentas() {
        String sufijo = String.valueOf(System.nanoTime());
        tokenConsultor = crearToken("consultor" + sufijo, Rol.CONSULTOR);
        tokenOrganizador = crearToken("organizador" + sufijo, Rol.ORGANIZADOR);
        tokenAdministrador = crearToken("admin" + sufijo, Rol.ADMINISTRADOR);
    }

    private String crearToken(String nombre, Rol rol) {
        Usuario usuario = new Usuario(
                nombre, nombre + "@example.com", passwordEncoder.encode("clave1234"), rol);
        usuarioRepository.save(usuario);
        return jwtService.generarToken(nombre, rol);
    }

    @Test
    void sinTokenResponde401ConMensaje() throws Exception {
        mockMvc.perform(get("/api/atletas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("No está autenticado."));
    }

    @Test
    void consultorPuedeLeer() throws Exception {
        mockMvc.perform(get("/api/atletas").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsultor))
                .andExpect(status().isOk());
    }

    @Test
    void consultorNoPuedeEscribir() throws Exception {
        mockMvc.perform(post("/api/atletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsultor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("El acceso está denegado."));
    }

    @Test
    void organizadorYAdministradorPuedenEscribir() throws Exception {
        mockMvc.perform(post("/api/atletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/atletas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdministrador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soloAdministradorEntraALaGestionDeCuentas() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenConsultor))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOrganizador))
                .andExpect(status().isForbidden());
    }
}
