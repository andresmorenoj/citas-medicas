package com.sursalud.citas.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sursalud.citas.model.Cita;
import com.sursalud.citas.model.EstadoCita;

/**
 * Acceso a datos de citas. Los metodos se generan automaticamente
 * a partir de su nombre (query methods de Spring Data JPA).
 */
@Repository
public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByPacienteIdOrderByFechaAscHoraAsc(Long pacienteId);

    List<Cita> findByMedicoIdOrderByFechaAscHoraAsc(Long medicoId);

    /** Verifica si el medico ya tiene una cita en esa fecha y hora (evita duplicidad). */
    boolean existsByMedicoIdAndFechaAndHoraAndEstado(Long medicoId, LocalDate fecha, LocalTime hora, EstadoCita estado);

    /** Verifica si el paciente ya tiene una cita en esa fecha y hora. */
    boolean existsByPacienteIdAndFechaAndHoraAndEstado(Long pacienteId, LocalDate fecha, LocalTime hora, EstadoCita estado);

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByMedicoId(Long medicoId);
}
