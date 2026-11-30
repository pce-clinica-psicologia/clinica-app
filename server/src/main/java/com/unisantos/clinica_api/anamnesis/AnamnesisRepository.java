package com.unisantos.clinica_api.anamnesis;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AnamnesisRepository extends JpaRepository<Anamnesis, Integer> {

  @Query("SELECT a FROM Anamnesis a WHERE a.patient.id = :patientId")
  Optional<Anamnesis> findByPatientId(@Param("patientId") Long patientId);

  @Query(
      "SELECT CASE WHEN COUNT(a) > 0 THEN TRUE ELSE FALSE END FROM Anamnesis a"
          + " WHERE a.patient.id = :patientId")
  boolean existsByPatientId(@Param("patientId") Long patientId);

  /** Anamneses of the patients currently linked to the logged-in psychologist. */
  @Query("SELECT a FROM Anamnesis a WHERE a.patient.professional.user.id = :userId")
  Page<Anamnesis> findByLinkedProfessionalUserId(@Param("userId") Long userId, Pageable pageable);
}
