package com.unisantos.clinica_api.anamnesis;

import org.springframework.stereotype.Component;

@Component
public class AnamnesisMapper {

  public AnamnesisDto toDto(Anamnesis anamnesis) {
    if (anamnesis == null) {
      return null;
    }
    return AnamnesisDto.builder()
        .id(anamnesis.getId())
        .patientId(anamnesis.getPatient() != null ? anamnesis.getPatient().getId() : null)
        .professionalId(
            anamnesis.getProfessional() != null ? anamnesis.getProfessional().getId() : null)
        .openingDate(anamnesis.getOpeningDate())
        .familyHistory(anamnesis.getFamilyHistory())
        .diagnosticHypothesis(anamnesis.getDiagnosticHypothesis())
        .generalNotes(anamnesis.getGeneralNotes())
        .treatmentPlan(anamnesis.getTreatmentPlan())
        .referrals(anamnesis.getReferrals())
        .build();
  }
}
