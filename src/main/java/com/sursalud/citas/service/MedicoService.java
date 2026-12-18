package com.sursalud.citas.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sursalud.citas.exception.RecursoNoEncontradoException;
import com.sursalud.citas.exception.ReglaNegocioException;
import com.sursalud.citas.model.Medico;
import com.sursalud.citas.repository.CitaRepository;
import com.sursalud.citas.repository.MedicoRepository;

/**
 * Lógica de negocio de médicos.
 */
@Service
public class MedicoService {

    private final MedicoRepository medicoRepository;
    private final CitaRepository citaRepository;

    public MedicoService(MedicoRepository medicoRepository, CitaRepository citaRepository) {
        this.medicoRepository = medicoRepository;
        this.citaRepository = citaRepository;
    }

    @Transactional(readOnly = true)
    public List<Medico> listar(String especialidad) {
        if (especialidad == null || especialidad.isBlank()) {
            return medicoRepository.findAll();
        }
        return medicoRepository.findByEspecialidadIgnoreCase(especialidad);
    }

    @Transactional(readOnly = true)
    public Medico buscarPorId(Long id) {
        return medicoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el medico con id " + id));
    }

    @Transactional
    public Medico crear(Medico medico) {
        medico.setId(null);
        return medicoRepository.save(medico);
    }

    @Transactional
    public Medico actualizar(Long id, Medico datos) {
        Medico medico = buscarPorId(id);
        medico.setNombre(datos.getNombre());
        medico.setEspecialidad(datos.getEspecialidad());
        medico.setConsultorio(datos.getConsultorio());
        return medicoRepository.save(medico);
    }

    @Transactional
    public void eliminar(Long id) {
        Medico medico = buscarPorId(id);
        if (citaRepository.existsByMedicoId(id)) {
            throw new ReglaNegocioException("No se puede eliminar el medico porque tiene citas registradas");
        }
        medicoRepository.delete(medico);
    }
}
