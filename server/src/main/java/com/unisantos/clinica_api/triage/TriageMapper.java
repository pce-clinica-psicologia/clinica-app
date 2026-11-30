package com.unisantos.clinica_api.triage;

import org.springframework.stereotype.Component;

@Component
public class TriageMapper {

  public TriageDto toDto(Triage triage) {
    if (triage == null) {
      return null;
    }
    return TriageDto.builder()
        .id(triage.getId())
        .patientId(triage.getPatient() != null ? triage.getPatient().getId() : null)
        .professionalId(triage.getProfessional() != null ? triage.getProfessional().getId() : null)
        .triageDate(triage.getTriageDate())
        .initialComplaint(triage.getInitialComplaint())
        .referralRecommendation(triage.getReferralRecommendation())
        .notes(triage.getNotes())
        .build();
  }
}
