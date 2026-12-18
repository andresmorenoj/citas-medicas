package com.sursalud.citas.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sursalud.citas.dto.CitaRequest;
import com.sursalud.citas.exception.RecursoNoEncontradoException;
import com.sursalud.citas.exception.ReglaNegocioException;
import com.sursalud.citas.model.Cita;
import com.sursalud.citas.model.EstadoCita;
import com.sursalud.citas.model.Medico;
import com.sursalud.citas.model.Paciente;
import com.sursalud.citas.repository.CitaRepository;

/**
 * Lógica de negocio de citas: solicitud, consulta, reprogramación y cancelación.
 */
@Service
public class CitaService {

    private final CitaRepository citaRepository;
    private final PacienteService pacienteService;
    private final MedicoService medicoService;

    public CitaService(CitaRepository citaRepository, PacienteService pacienteService, MedicoService medicoService) {
        this.citaRepository = citaRepository;
        this.pacienteService = pacienteService;
        this.medicoService = medicoService;
    }

    @Transactional(readOnly = true)
    public List<Cita> listar() {
        return citaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Cita buscarPorId(Long id) {
        return citaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la cita con id " + id));
    }

    /** Historial de citas de un paciente. */
    @Transactional(readOnly = true)
    public List<Cita> listarPorPaciente(Long pacienteId) {
        pacienteService.buscarPorId(pacienteId);
        return citaRepository.findByPacienteIdOrderByFechaAscHoraAsc(pacienteId);
    }

    /** Agenda de un médico. */
    @Transactional(readOnly = true)
    public List<Cita> listarPorMedico(Long medicoId) {
        medicoService.buscarPorId(medicoId);
        return citaRepository.findByMedicoIdOrderByFechaAscHoraAsc(medicoId);
    }

    @Transactional
    public Cita crear(CitaRequest solicitud) {
        Paciente paciente = pacienteService.buscarPorId(solicitud.pacienteId());
        Medico medico = medicoService.buscarPorId(solicitud.medicoId());

        validarDisponibilidadMedico(solicitud);
        validarDisponibilidadPaciente(solicitud);

        Cita cita = new Cita(solicitud.fecha(), solicitud.hora(), EstadoCita.PROGRAMADA, paciente, medico);
        return citaRepository.save(cita);
    }

    /** Cambia fecha, hora, paciente o médico de una cita programada. */
    @Transactional
    public Cita reprogramar(Long id, CitaRequest solicitud) {
        Cita cita = buscarPorId(id);
        validarQueEsteProgramada(cita);

        Paciente paciente = pacienteService.buscarPorId(solicitud.pacienteId());
        Medico medico = medicoService.buscarPorId(solicitud.medicoId());

        // Solo se valida la disponibilidad de lo que cambia, para que la cita no choque consigo misma
        boolean cambiaHorario = !cita.getFecha().equals(solicitud.fecha()) || !cita.getHora().equals(solicitud.hora());
        if (cambiaHorario || !cita.getMedico().getId().equals(medico.getId())) {
            validarDisponibilidadMedico(solicitud);
        }
        if (cambiaHorario || !cita.getPaciente().getId().equals(paciente.getId())) {
            validarDisponibilidadPaciente(solicitud);
        }

        cita.setPaciente(paciente);
        cita.setMedico(medico);
        cita.setFecha(solicitud.fecha());
        cita.setHora(solicitud.hora());
        return citaRepository.save(cita);
    }

    /** Marca la cita como atendida por el médico. */
    @Transactional
    public Cita marcarAtendida(Long id) {
        Cita cita = buscarPorId(id);
        validarQueEsteProgramada(cita);
        cita.setEstado(EstadoCita.ATENDIDA);
        return citaRepository.save(cita);
    }

    /**
     * Cancela la cita cambiando su estado a CANCELADA. No se borra el registro
     * para conservar el historial del paciente.
     */
    @Transactional
    public Cita cancelar(Long id) {
        Cita cita = buscarPorId(id);
        validarQueEsteProgramada(cita);
        cita.setEstado(EstadoCita.CANCELADA);
        return citaRepository.save(cita);
    }

    /** Evita la duplicidad: un médico no puede tener dos citas programadas a la misma hora. */
    private void validarDisponibilidadMedico(CitaRequest solicitud) {
        if (citaRepository.existsByMedicoIdAndFechaAndHoraAndEstado(
                solicitud.medicoId(), solicitud.fecha(), solicitud.hora(), EstadoCita.PROGRAMADA)) {
            throw new ReglaNegocioException("El medico ya tiene una cita programada el "
                    + solicitud.fecha() + " a las " + solicitud.hora());
        }
    }

    /** Un paciente no puede tener dos citas programadas a la misma hora. */
    private void validarDisponibilidadPaciente(CitaRequest solicitud) {
        if (citaRepository.existsByPacienteIdAndFechaAndHoraAndEstado(
                solicitud.pacienteId(), solicitud.fecha(), solicitud.hora(), EstadoCita.PROGRAMADA)) {
            throw new ReglaNegocioException("El paciente ya tiene una cita programada el "
                    + solicitud.fecha() + " a las " + solicitud.hora());
        }
    }

    private void validarQueEsteProgramada(Cita cita) {
        if (cita.getEstado() != EstadoCita.PROGRAMADA) {
            throw new ReglaNegocioException("La cita " + cita.getId() + " no se puede modificar porque esta "
                    + cita.getEstado());
        }
    }
}
