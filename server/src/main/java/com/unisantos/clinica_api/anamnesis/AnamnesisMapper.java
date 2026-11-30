package com.unisantos.clinica_api.anamnesis;

import java.util.List;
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
        .complaintIds(
            anamnesis.getComplaints() == null
                ? List.of()
                : anamnesis.getComplaints().stream().map(c -> c.getComplaint().getId()).toList())
        .emotionIds(
            anamnesis.getEmotions() == null
                ? List.of()
                : anamnesis.getEmotions().stream().map(e -> e.getEmotion().getId()).toList())
        .build();
  }
}
