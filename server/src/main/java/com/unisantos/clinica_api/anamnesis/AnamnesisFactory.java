package com.unisantos.clinica_api.anamnesis;

import com.unisantos.clinica_api.common.exception.ValidationException;
import com.unisantos.clinica_api.patient.Patient;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Builds and updates Anamnesis rows. The patient is loaded (and access checked) by the service
 * before it gets here.
 */
@Component
public class AnamnesisFactory {

  private final AnamnesisComplaintsRepository complaintsRepository;
  private final AnamnesisEmotionsRepository emotionsRepository;

  public AnamnesisFactory(
      AnamnesisComplaintsRepository complaintsRepository,
      AnamnesisEmotionsRepository emotionsRepository) {
    this.complaintsRepository = complaintsRepository;
    this.emotionsRepository = emotionsRepository;
  }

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
    anamnesis.setComplaints(new ArrayList<>());
    anamnesis.setEmotions(new ArrayList<>());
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
    if (dto.getComplaintIds() != null) {
      syncComplaints(existing, dto.getComplaintIds());
    }
    if (dto.getEmotionIds() != null) {
      syncEmotions(existing, dto.getEmotionIds());
    }
    return existing;
  }

  /**
   * Makes the ticked complaints match the ids sent. Only the difference is touched: removing and
   * re-adding the same complaint in one save would hit the UNIQUE (anamnesis, complaint) key,
   * because Hibernate runs the inserts before the deletes.
   */
  private void syncComplaints(Anamnesis anamnesis, List<Integer> ids) {
    if (anamnesis.getComplaints() == null) {
      anamnesis.setComplaints(new ArrayList<>());
    }
    Set<Integer> wanted = new LinkedHashSet<>(ids);
    anamnesis.getComplaints().removeIf(c -> !wanted.contains(c.getComplaint().getId()));
    Set<Integer> present =
        anamnesis.getComplaints().stream()
            .map(c -> c.getComplaint().getId())
            .collect(Collectors.toSet());
    for (Integer id : wanted) {
      if (!present.contains(id)) {
        AnamnesisComplaints complaint =
            complaintsRepository
                .findById(id)
                .orElseThrow(() -> new ValidationException("Invalid complaint id: " + id));
        anamnesis
            .getComplaints()
            .add(AnamnesisComplaint.builder().anamnesis(anamnesis).complaint(complaint).build());
      }
    }
  }

  /** Same as syncComplaints, for the ticked emotions. */
  private void syncEmotions(Anamnesis anamnesis, List<Integer> ids) {
    if (anamnesis.getEmotions() == null) {
      anamnesis.setEmotions(new ArrayList<>());
    }
    Set<Integer> wanted = new LinkedHashSet<>(ids);
    anamnesis.getEmotions().removeIf(e -> !wanted.contains(e.getEmotion().getId()));
    Set<Integer> present =
        anamnesis.getEmotions().stream()
            .map(e -> e.getEmotion().getId())
            .collect(Collectors.toSet());
    for (Integer id : wanted) {
      if (!present.contains(id)) {
        AnamnesisEmotions emotion =
            emotionsRepository
                .findById(id)
                .orElseThrow(() -> new ValidationException("Invalid emotion id: " + id));
        anamnesis
            .getEmotions()
            .add(AnamnesisEmotion.builder().anamnesis(anamnesis).emotion(emotion).build());
      }
    }
  }
}
