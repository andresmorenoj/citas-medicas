package com.sursalud.citas.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de los endpoints REST de pacientes (CRUD completo y validaciones).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PacienteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String PACIENTE_JSON = """
            {"nombre": "Pedro Ruiz", "documento": "1098765432", "telefono": "3011112233", "correo": "pedro@correo.com"}
            """;

    @Test
    void listarPacientesRetorna200() throws Exception {
        mockMvc.perform(get("/pacientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void crearPacienteRetorna201() throws Exception {
        mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(PACIENTE_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.nombre").value("Pedro Ruiz"));
    }

    @Test
    void crearPacienteConDatosInvalidosRetorna400() throws Exception {
        String invalido = """
                {"nombre": "", "documento": "abc", "telefono": "1", "correo": "no-es-correo"}
                """;
        mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").exists());
    }

    @Test
    void crearPacienteConDocumentoRepetidoRetorna409() throws Exception {
        mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(PACIENTE_JSON))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(PACIENTE_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void actualizarPacienteRetorna200() throws Exception {
        String actualizado = """
                {"nombre": "Juan Perez Gomez", "documento": "1012345678", "telefono": "3000000000", "correo": "juan@correo.com"}
                """;
        mockMvc.perform(put("/pacientes/1").contentType(MediaType.APPLICATION_JSON).content(actualizado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Juan Perez Gomez"));
    }

    @Test
    void consultarPacienteInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/pacientes/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void eliminarPacienteSinCitasRetorna204() throws Exception {
        String respuesta = mockMvc.perform(post("/pacientes").contentType(MediaType.APPLICATION_JSON).content(PACIENTE_JSON))
                .andReturn().getResponse().getContentAsString();
        String id = respuesta.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete("/pacientes/" + id))
                .andExpect(status().isNoContent());
    }
}
