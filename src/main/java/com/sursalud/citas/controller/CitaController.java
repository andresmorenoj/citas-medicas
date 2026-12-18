package com.sursalud.citas.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sursalud.citas.dto.CitaRequest;
import com.sursalud.citas.model.Cita;
import com.sursalud.citas.service.CitaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints REST para la gestión de citas médicas.
 */
@RestController
@RequestMapping("/citas")
@Tag(name = "Citas", description = "Solicitud, consulta y cancelación de citas")
public class CitaController {

    private final CitaService citaService;

    public CitaController(CitaService citaService) {
        this.citaService = citaService;
    }

    @GetMapping
    @Operation(summary = "Consultar todas las citas")
    public List<Cita> listar() {
        return citaService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una cita por id")
    public Cita buscarPorId(@PathVariable Long id) {
        return citaService.buscarPorId(id);
    }

    @GetMapping("/paciente/{pacienteId}")
    @Operation(summary = "Consultar las citas (historial) de un paciente")
    public List<Cita> listarPorPaciente(@PathVariable Long pacienteId) {
        return citaService.listarPorPaciente(pacienteId);
    }

    @GetMapping("/medico/{medicoId}")
    @Operation(summary = "Consultar la agenda de un médico")
    public List<Cita> listarPorMedico(@PathVariable Long medicoId) {
        return citaService.listarPorMedico(medicoId);
    }

    @PostMapping
    @Operation(summary = "Solicitar (crear) una cita")
    public ResponseEntity<Cita> crear(@Valid @RequestBody CitaRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citaService.crear(solicitud));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Reprogramar una cita")
    public Cita reprogramar(@PathVariable Long id, @Valid @RequestBody CitaRequest solicitud) {
        return citaService.reprogramar(id, solicitud);
    }

    @PatchMapping("/{id}/atender")
    @Operation(summary = "Marcar una cita como atendida")
    public Cita marcarAtendida(@PathVariable Long id) {
        return citaService.marcarAtendida(id);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar una cita (cambia su estado a CANCELADA)")
    public Cita cancelar(@PathVariable Long id) {
        return citaService.cancelar(id);
    }
}
