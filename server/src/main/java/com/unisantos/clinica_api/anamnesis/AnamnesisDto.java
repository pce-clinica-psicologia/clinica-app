package com.unisantos.clinica_api.anamnesis;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Anamnesis request and response. The byte[] fields travel base64-encoded in JSON and hold
 * ciphertext produced by the client.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnamnesisDto {

  private Integer id;

  @NotNull private Long patientId;

  private Long professionalId;

  private LocalDateTime openingDate;

  private byte[] familyHistory;

  private byte[] diagnosticHypothesis;

  private byte[] generalNotes;

  private byte[] treatmentPlan;

  private byte[] referrals;

  /** Ids from GET /lookups/anamnesis-complaints. On edit, null keeps the current list. */
  private List<Integer> complaintIds;

  /** Ids from GET /lookups/anamnesis-emotions. On edit, null keeps the current list. */
  private List<Integer> emotionIds;
}
