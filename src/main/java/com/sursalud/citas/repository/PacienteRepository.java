package com.sursalud.citas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sursalud.citas.model.Paciente;

/**
 * Acceso a datos de pacientes. JpaRepository aporta las operaciones CRUD
 * (save, findAll, findById, deleteById, ...) implementadas por Spring Data JPA.
 */
@Repository
public interface PacienteRepository extends JpaRepository<Paciente, Long> {

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);
}
