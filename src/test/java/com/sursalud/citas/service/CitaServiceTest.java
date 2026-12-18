package com.sursalud.citas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.sursalud.citas.dto.CitaRequest;
import com.sursalud.citas.exception.RecursoNoEncontradoException;
import com.sursalud.citas.exception.ReglaNegocioException;
import com.sursalud.citas.model.Cita;
import com.sursalud.citas.model.EstadoCita;
import com.sursalud.citas.model.Medico;
import com.sursalud.citas.model.Paciente;

/**
 * Pruebas de las reglas de negocio de citas sobre la base de datos H2.
 * Cada prueba se ejecuta en una transacción que se revierte al terminar.
 */
@SpringBootTest
@Transactional
class CitaServiceTest {

    @Autowired
    private CitaService citaService;

    @Autowired
    private PacienteService pacienteService;

    @Autowired
    private MedicoService medicoService;

    private final LocalDate manana = LocalDate.now().plusDays(1);

    @Test
    void crearCitaQuedaProgramada() {
        Paciente paciente = pacienteService.crear(new Paciente("Pedro Ruiz", "1098765432", "3011112233", "pedro@correo.com"));
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));

        Cita cita = citaService.crear(new CitaRequest(paciente.getId(), medico.getId(), manana, LocalTime.of(9, 0)));

        assertNotNull(cita.getId());
        assertEquals(EstadoCita.PROGRAMADA, cita.getEstado());
    }

    @Test
    void noPermiteCitaDuplicadaParaElMismoMedico() {
        Paciente p1 = pacienteService.crear(new Paciente("Pedro Ruiz", "1098765432", "3011112233", "pedro@correo.com"));
        Paciente p2 = pacienteService.crear(new Paciente("Lucia Mora", "1087654321", "3022223344", "lucia@correo.com"));
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));

        citaService.crear(new CitaRequest(p1.getId(), medico.getId(), manana, LocalTime.of(9, 0)));

        assertThrows(ReglaNegocioException.class, () ->
                citaService.crear(new CitaRequest(p2.getId(), medico.getId(), manana, LocalTime.of(9, 0))));
    }

    @Test
    void cancelarCitaCambiaElEstadoYLiberaElHorario() {
        Paciente paciente = pacienteService.crear(new Paciente("Pedro Ruiz", "1098765432", "3011112233", "pedro@correo.com"));
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));
        Cita cita = citaService.crear(new CitaRequest(paciente.getId(), medico.getId(), manana, LocalTime.of(9, 0)));

        Cita cancelada = citaService.cancelar(cita.getId());

        assertEquals(EstadoCita.CANCELADA, cancelada.getEstado());
        // El horario queda libre para otra cita
        assertNotNull(citaService.crear(new CitaRequest(paciente.getId(), medico.getId(), manana, LocalTime.of(9, 0))));
    }

    @Test
    void noPermiteCancelarUnaCitaYaCancelada() {
        Paciente paciente = pacienteService.crear(new Paciente("Pedro Ruiz", "1098765432", "3011112233", "pedro@correo.com"));
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));
        Cita cita = citaService.crear(new CitaRequest(paciente.getId(), medico.getId(), manana, LocalTime.of(9, 0)));
        citaService.cancelar(cita.getId());

        assertThrows(ReglaNegocioException.class, () -> citaService.cancelar(cita.getId()));
    }

    @Test
    void crearCitaConPacienteInexistenteLanzaError() {
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));

        assertThrows(RecursoNoEncontradoException.class, () ->
                citaService.crear(new CitaRequest(999L, medico.getId(), manana, LocalTime.of(9, 0))));
    }

    @Test
    void noPermiteEliminarPacienteConCitas() {
        Paciente paciente = pacienteService.crear(new Paciente("Pedro Ruiz", "1098765432", "3011112233", "pedro@correo.com"));
        Medico medico = medicoService.crear(new Medico("Sofia Diaz", "Dermatologia", "C-301"));
        citaService.crear(new CitaRequest(paciente.getId(), medico.getId(), manana, LocalTime.of(9, 0)));

        assertThrows(ReglaNegocioException.class, () -> pacienteService.eliminar(paciente.getId()));
    }
}
