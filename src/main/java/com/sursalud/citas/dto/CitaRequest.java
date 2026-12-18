package com.sursalud.citas.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

/**
 * Datos que envía el cliente para crear o reprogramar una cita.
 * Se reciben solo los id del paciente y del médico en lugar de los objetos completos.
 */
public record CitaRequest(

        @NotNull(message = "El id del paciente es obligatorio")
        Long pacienteId,

        @NotNull(message = "El id del medico es obligatorio")
        Long medicoId,

        @NotNull(message = "La fecha es obligatoria (formato yyyy-MM-dd)")
        @FutureOrPresent(message = "La fecha no puede ser anterior a hoy")
        LocalDate fecha,

        @NotNull(message = "La hora es obligatoria (formato HH:mm)")
        LocalTime hora) {
}
