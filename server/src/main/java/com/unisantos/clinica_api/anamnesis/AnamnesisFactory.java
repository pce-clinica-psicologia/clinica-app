package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * Builds and updates Anamnesis rows. The patient is loaded (and access checked) by the service
 * before it gets here.
 */
@Component
public class AnamnesisFactory {

  /** Recorded under the psychologist linked to the patient, like the triage. */
  public Anamnesis create(AnamnesisDto dto, Patient patient) {
    if (patient.getProfessional() == null) {
      throw new ValidationException(
          "Patient has no linked psychologist — link one before the anamnesis");
    }
    Anamnesis anamnesis = new Anamnesis();
    anamnesis.setPatient(patient);
    anamnesis.setProfessional(patient.getProfessional());
    anamnesis.setOpeningDate(LocalDateTime.now());
    return update(anamnesis, dto);
  }

  /** Only the clinical fields change; patient, professional and opening date stay as recorded. */
  public Anamnesis update(Anamnesis existing, AnamnesisDto dto) {
    if (dto.getFamilyHistory() != null) {
      existing.setFamilyHistory(dto.getFamilyHistory());
    }
    if (dto.getDiagnosticHypothesis() != null) {
      existing.setDiagnosticHypothesis(dto.getDiagnosticHypothesis());
    }
    if (dto.getGeneralNotes() != null) {
      existing.setGeneralNotes(dto.getGeneralNotes());
    }
    if (dto.getTreatmentPlan() != null) {
      existing.setTreatmentPlan(dto.getTreatmentPlan());
    }
    if (dto.getReferrals() != null) {
      existing.setReferrals(dto.getReferrals());
    }
    return existing;
  }
}
