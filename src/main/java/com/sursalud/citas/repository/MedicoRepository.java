package com.sursalud.citas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sursalud.citas.model.Medico;

/**
 * Acceso a datos de medicos.
 */
@Repository
public interface MedicoRepository extends JpaRepository<Medico, Long> {

    List<Medico> findByEspecialidadIgnoreCase(String especialidad);
}
