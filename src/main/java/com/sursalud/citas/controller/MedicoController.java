package com.sursalud.citas.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sursalud.citas.model.Medico;
import com.sursalud.citas.service.MedicoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints REST para la gestion de medicos.
 */
@RestController
@RequestMapping("/medicos")
@Tag(name = "Medicos", description = "Registro y consulta de medicos")
public class MedicoController {

    private final MedicoService medicoService;

    public MedicoController(MedicoService medicoService) {
        this.medicoService = medicoService;
    }

    @GetMapping
    @Operation(summary = "Consultar medicos (opcionalmente filtrados por especialidad)")
    public List<Medico> listar(@RequestParam(required = false) String especialidad) {
        return medicoService.listar(especialidad);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un medico por id")
    public Medico buscarPorId(@PathVariable Long id) {
        return medicoService.buscarPorId(id);
    }

    @PostMapping
    @Operation(summary = "Registrar un medico")
    public ResponseEntity<Medico> crear(@Valid @RequestBody Medico medico) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicoService.crear(medico));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar los datos de un medico")
    public Medico actualizar(@PathVariable Long id, @Valid @RequestBody Medico medico) {
        return medicoService.actualizar(id, medico);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un medico (solo si no tiene citas)")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        medicoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
