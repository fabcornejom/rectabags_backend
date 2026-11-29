package com.rectabags.backend.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.rectabags.backend.repository.UsuarioRepository;
import com.rectabags.backend.security.JwtUtil;
import com.rectabags.backend.util.RunUtil;

import jakarta.persistence.EntityManager;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UsuarioFechaNacimientoHttpTest {
    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JwtUtil jwt;
    @Autowired private EntityManager entidades;
    private MockMvc mvc;
    private String correo;
    private String run;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        correo = "fecha." + UUID.randomUUID() + "@gmail.com";
        do {
            String cuerpo = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 30_000_000));
            run = null;
            for (char dv : "0123456789K".toCharArray()) {
                if (RunUtil.esValido(cuerpo + dv)) { run = cuerpo + dv; break; }
            }
        } while (run == null || usuarios.existsByRun(run));
    }

    private String registro(String fechaJson) {
        return """
                {"run":"%s","nombre":"Fecha","apellido":"Prueba","correo":"%s",
                 "contrasena":"Prueba123!","fechaNacimiento":%s}
                """.formatted(run, correo, fechaJson);
    }

    @AfterTransaction
    void noDejaUsuariosFicticios() {
        assertFalse(usuarios.existsByCorreo(correo));
    }

    @Test
    void registroLoginPerfilYEdicionConservanLaFechaSinDesplazarElDia() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(registro("\"2000-02-29\"")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fechaNacimiento").value("2000-02-29"));
        entidades.flush();
        entidades.clear();
        var usuario = usuarios.findByCorreo(correo).orElseThrow();
        assertEquals(LocalDate.of(2000, 2, 29), usuario.getFechaNacimiento());
        String token = "Bearer " + jwt.generarToken(usuario);

        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + correo + "\",\"contrasena\":\"Prueba123!\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.usuario.fechaNacimiento").value("2000-02-29"));
        mvc.perform(get("/api/v1/usuarios/me").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fechaNacimiento").value("2000-02-29"));

        mvc.perform(put("/api/v1/usuarios/me").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Fecha\",\"apellido\":\"Prueba\",\"fechaNacimiento\":\"1999-12-31\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fechaNacimiento").value("1999-12-31"));
        entidades.flush();
        entidades.clear();
        assertEquals(LocalDate.of(1999, 12, 31), usuarios.findByCorreo(correo).orElseThrow().getFechaNacimiento());

        mvc.perform(put("/api/v1/usuarios/me").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Fecha\",\"apellido\":\"Prueba\",\"fechaNacimiento\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fechaNacimiento").doesNotExist());
        entidades.flush();
        entidades.clear();
        assertNull(usuarios.findByCorreo(correo).orElseThrow().getFechaNacimiento());
    }

    @Test
    void registroPermiteUnaFechaNula() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(registro("null")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fechaNacimiento").doesNotExist());
        entidades.flush();
        entidades.clear();
        assertNull(usuarios.findByCorreo(correo).orElseThrow().getFechaNacimiento());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2999-01-01", "2023-02-29", "no-es-fecha", "29/02/2000"})
    void fechaFuturaOInvalidaResponde400SinCrearUsuario(String fecha) throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content(registro("\"" + fecha + "\"")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").isNotEmpty());
        assertFalse(usuarios.existsByCorreo(correo));
    }
}
