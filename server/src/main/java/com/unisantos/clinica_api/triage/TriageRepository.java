package com.unisantos.clinica_api.triage;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TriageRepository extends JpaRepository<Triage, Integer> {

  @Query("SELECT t FROM Triage t WHERE t.patient.id = :patientId")
  Optional<Triage> findByPatientId(@Param("patientId") Long patientId);

  @Query(
      "SELECT CASE WHEN COUNT(t) > 0 THEN TRUE ELSE FALSE END FROM Triage t"
          + " WHERE t.patient.id = :patientId")
  boolean existsByPatientId(@Param("patientId") Long patientId);

  /** Triages of the patients currently linked to the logged-in psychologist. */
  @Query("SELECT t FROM Triage t WHERE t.patient.professional.user.id = :userId")
  Page<Triage> findByLinkedProfessionalUserId(@Param("userId") Long userId, Pageable pageable);
}
