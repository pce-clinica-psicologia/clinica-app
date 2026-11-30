package com.unisantos.clinica_api.triage;

import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * Builds and updates Triage rows. The patient is loaded (and access checked) by the service before
 * it gets here.
 */
@Component
public class TriageFactory {

  /**
   * The triage is recorded under the psychologist linked to the patient — the same person who will
   * follow the case, which is what lets them reopen it later.
   */
  public Triage create(TriageDto dto, Patient patient) {
    if (patient.getProfessional() == null) {
      throw new ValidationException(
          "Patient has no linked psychologist — link one before the triage");
    }
    Triage triage = new Triage();
    triage.setPatient(patient);
    triage.setProfessional(patient.getProfessional());
    triage.setTriageDate(LocalDateTime.now());
    triage.setInitialComplaint(dto.getInitialComplaint());
    triage.setReferralRecommendation(dto.getReferralRecommendation());
    triage.setNotes(dto.getNotes());
    return triage;
  }

  /** Only the clinical fields change; patient, professional and date stay as recorded. */
  public Triage update(Triage existing, TriageDto dto) {
    if (dto.getInitialComplaint() != null) {
      existing.setInitialComplaint(dto.getInitialComplaint());
    }
    if (dto.getReferralRecommendation() != null) {
      existing.setReferralRecommendation(dto.getReferralRecommendation());
    }
    if (dto.getNotes() != null) {
      existing.setNotes(dto.getNotes());
    }
    return existing;
  }
}
