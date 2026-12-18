package com.sursalud.citas.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sursalud.citas.exception.RecursoNoEncontradoException;
import com.sursalud.citas.exception.ReglaNegocioException;
import com.sursalud.citas.model.Paciente;
import com.sursalud.citas.repository.CitaRepository;
import com.sursalud.citas.repository.PacienteRepository;

/**
 * Logica de negocio de pacientes.
 */
@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;
    private final CitaRepository citaRepository;

    // Inyeccion de dependencias por constructor
    public PacienteService(PacienteRepository pacienteRepository, CitaRepository citaRepository) {
        this.pacienteRepository = pacienteRepository;
        this.citaRepository = citaRepository;
    }

    @Transactional(readOnly = true)
    public List<Paciente> listar() {
        return pacienteRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Paciente buscarPorId(Long id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el paciente con id " + id));
    }

    @Transactional
    public Paciente crear(Paciente paciente) {
        if (pacienteRepository.existsByDocumento(paciente.getDocumento())) {
            throw new ReglaNegocioException("Ya existe un paciente con el documento " + paciente.getDocumento());
        }
        paciente.setId(null);
        return pacienteRepository.save(paciente);
    }

    @Transactional
    public Paciente actualizar(Long id, Paciente datos) {
        Paciente paciente = buscarPorId(id);
        if (pacienteRepository.existsByDocumentoAndIdNot(datos.getDocumento(), id)) {
            throw new ReglaNegocioException("Ya existe otro paciente con el documento " + datos.getDocumento());
        }
        paciente.setNombre(datos.getNombre());
        paciente.setDocumento(datos.getDocumento());
        paciente.setTelefono(datos.getTelefono());
        paciente.setCorreo(datos.getCorreo());
        return pacienteRepository.save(paciente);
    }

    @Transactional
    public void eliminar(Long id) {
        Paciente paciente = buscarPorId(id);
        // No se elimina un paciente con citas para no perder su historial
        if (citaRepository.existsByPacienteId(id)) {
            throw new ReglaNegocioException("No se puede eliminar el paciente porque tiene citas registradas");
        }
        pacienteRepository.delete(paciente);
    }
}
